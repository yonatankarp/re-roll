package com.yonatankarp.reroll.github.store

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

/**
 * GitHub on this machine, at 127.0.0.1 for its site and at localhost for its API, as it answers for stores. The store
 * `oldroad-press/tales` is public: its [listing] under its "store" release's download link, which redirects to the
 * file as GitHub's does. The store `mere-press/private-tales` is private: its release is described by the API only to
 * [token], listing its store.json as asset 7, which redirects to the file on the site; [authorized] records whether a
 * token reached the file. The store `oldroad-press/silent` never answers until [close], and `oldroad-press/astray`'s
 * download link redirects away from GitHub, to `elsewhere.invalid`. Anything else answers 404.
 */
internal class StoreHost(private val listing: ByteArray, private val token: String) : AutoCloseable {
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
            "/oldroad-press/silent/releases/download/store/store.json" -> closing.await()
            "/oldroad-press/astray/releases/download/store/store.json" -> exchange.redirect("http://elsewhere.invalid/store.json")
            else -> exchange.sendResponseHeaders(NOT_FOUND, -1)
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
