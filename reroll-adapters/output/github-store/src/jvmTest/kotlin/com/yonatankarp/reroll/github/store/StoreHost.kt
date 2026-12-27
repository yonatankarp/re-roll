package com.yonatankarp.reroll.github.store

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

/**
 * GitHub on this machine, at 127.0.0.1 for its site and at localhost for its API, as it answers for stores. The store
 * `oldroad-press/tales` is public: its [listing] under its "store" release's download link, which redirects to the
 * file as GitHub's does. The store `mere-press/private-tales` is private: its release is described by the API only to
 * [token], listing its store.json as asset 7, which redirects to the file on the site; [authorized] records whether a
 * token reached the file. Each of the [zips] is a file of both releases, named as its key, redirecting to the file on
 * the site as the listing does (the private release lists `tale.zip` as asset 6). Two more files of the public release
 * are served slowly: `stalls.zip` sends a piece and then nothing until [close], and `dribbles.zip` is [DRIBBLED],
 * sent in pieces [PAUSE] apart. The store `oldroad-press/silent` never answers until [close]. Anything else answers
 * The store `oldroad-press/astray`'s download link redirects away from GitHub, to `elsewhere.invalid`. Anything else
 * answers 404.
 */
internal class StoreHost(
    private val listing: ByteArray,
    private val token: String,
    private val zips: Map<String, ByteArray> = emptyMap(),
) : AutoCloseable {
    @Volatile
    var authorized: Boolean? = null
        private set
    private val closing = CountDownLatch(1)
    private val handlers = Executors.newCachedThreadPool()
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        executor = handlers
        createContext("/") { exchange -> exchange.use { answer(it) } }
        start()
    }

    /** The site, as the game is pointed at it. */
    val site: URI get() = URI.create("http://127.0.0.1:${server.address.port}")

    /** The API, as the game is pointed at it. */
    val api: URI get() = URI.create("http://localhost:${server.address.port}")

    private fun answer(exchange: HttpExchange) {
        val bearer = exchange.requestHeaders.getFirst("Authorization")
        when (exchange.requestURI.path) {
            "/oldroad-press/tales/releases/download/store/store.json" -> exchange.redirect("$site/files/store.json")
            "/files/store.json" -> {
                authorized = bearer != null
                exchange.sendResponseHeaders(OK, listing.size.toLong())
                exchange.responseBody.write(listing)
            }
            "/repos/mere-press/private-tales/releases/tags/store" -> exchange.privately(bearer) {
                val release = """{"tag_name": "store", "assets": [{"id": 6, "name": "tale.zip"}, {"id": 7, "name": "store.json"}]}""".encodeToByteArray()
                sendResponseHeaders(OK, release.size.toLong())
                responseBody.write(release)
            }
            "/repos/mere-press/private-tales/releases/assets/7" -> exchange.privately(bearer) { redirect("$site/files/store.json") }
            "/repos/mere-press/private-tales/releases/assets/6" -> exchange.privately(bearer) { redirect("$site/files/tale.zip") }
            "/oldroad-press/silent/releases/download/store/store.json" -> closing.await()
            "/oldroad-press/astray/releases/download/store/store.json" -> exchange.redirect("http://elsewhere.invalid/store.json")
            "/oldroad-press/tales/releases/download/store/stalls.zip" -> exchange.stalling()
            "/oldroad-press/tales/releases/download/store/dribbles.zip" -> exchange.dribbling()
            else -> exchange.zip()
        }
    }

    private fun HttpExchange.zip() {
        val name = requestURI.path.substringAfterLast('/')
        val zip = zips[name]
        when {
            zip == null -> sendResponseHeaders(NOT_FOUND, -1)
            requestURI.path.startsWith("/files/") -> {
                sendResponseHeaders(OK, zip.size.toLong())
                responseBody.write(zip)
            }
            requestURI.path == "/oldroad-press/tales/releases/download/store/$name" -> redirect("$site/files/$name")
            else -> sendResponseHeaders(NOT_FOUND, -1)
        }
    }

    private fun HttpExchange.stalling() {
        sendResponseHeaders(OK, 0)
        responseBody.write(DRIBBLED, 0, 1)
        responseBody.flush()
        closing.await()
    }

    private fun HttpExchange.dribbling() {
        sendResponseHeaders(OK, 0)
        for (piece in DRIBBLED.indices) {
            Thread.sleep(PAUSE.toMillis())
            responseBody.write(DRIBBLED, piece, 1)
            responseBody.flush()
        }
    }

    private fun HttpExchange.privately(bearer: String?, answer: HttpExchange.() -> Unit) {
        if (bearer == "Bearer $token") answer() else sendResponseHeaders(UNAUTHORIZED, -1)
    }

    private fun HttpExchange.redirect(to: String) {
        responseHeaders.add("Location", to)
        sendResponseHeaders(FOUND, -1)
    }

    override fun close() {
        closing.countDown()
        server.stop(0)
        handlers.shutdownNow()
    }
}

private const val OK = 200
private const val FOUND = 302
private const val UNAUTHORIZED = 401
private const val NOT_FOUND = 404

/** The zip `dribbles.zip` holds, sent a byte at a time. */
internal val DRIBBLED = "zip".encodeToByteArray()

/** How long `dribbles.zip` waits before each of its pieces. */
internal val PAUSE: Duration = Duration.ofMillis(300)
