package com.yonatankarp.reroll.github.release

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

/**
 * A releases page on this machine, as GitHub's answers it: each of [files] under /download/<name>, and the newest
 * release's files reached through /latest/<name>, which redirects there as GitHub's latest download link does. Lines
 * that go wrong are there too, each for any of the files: /away/<name> redirects to the file on another host,
 * /silent/<name> never answers, /stalling/<name> answers with the first ten bytes and no more, /trickling/<name>
 * sends a byte at a time, slowly, /endless/<name> sends the file over and over without end, /looping/<name>
 * redirects to itself, and /delayed/<name> waits a second, then redirects to the line that never answers. Any other path answers 404. [stalled] counts down once a line has gone quiet, [abandoned] once
 * the game has let go of a line still sending; [close] lets every quiet line go.
 */
internal class ReleasePage(private val files: Map<String, ByteArray>) : AutoCloseable {
    val stalled = CountDownLatch(1)
    val abandoned = CountDownLatch(1)
    private val closing = CountDownLatch(1)
    private val handlers = Executors.newCachedThreadPool()
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        executor = handlers
        createContext("/") { exchange -> exchange.use { answer(it) } }
        start()
    }

    /** Where [path] is on this page. */
    fun at(path: String): URI = URI.create("http://127.0.0.1:${server.address.port}$path")

    private fun answer(exchange: HttpExchange) {
        val path = exchange.requestURI.path
        val file = files[path.substringAfterLast('/')]
        val line = path.substringBeforeLast('/')
        when {
            file == null -> exchange.sendResponseHeaders(NOT_FOUND, -1)
            line == "/latest" -> exchange.redirect("/download/${path.substringAfterLast('/')}")
            line == "/away" -> exchange.redirect("http://localhost:${server.address.port}/download/${path.substringAfterLast('/')}")
            line == "/download" -> {
                exchange.sendResponseHeaders(OK, file.size.toLong())
                exchange.responseBody.write(file)
            }
            line == "/looping" -> exchange.redirect(path)
            line == "/delayed" -> {
                Thread.sleep(DELAYED_MS)
                exchange.redirect("/silent/${path.substringAfterLast('/')}")
            }
            line == "/silent" -> goQuiet()
            line == "/stalling" -> {
                exchange.sendResponseHeaders(OK, file.size.toLong())
                exchange.responseBody.write(file, 0, STALLING_AFTER)
                exchange.responseBody.flush()
                goQuiet()
            }
            line == "/trickling" -> exchange.sending(file.size.toLong()) {
                file.forEach { byte ->
                    if (closing.count == 0L) return@sending
                    write(byte.toInt())
                    flush()
                    Thread.sleep(TRICKLING_EVERY_MS)
                }
            }
            line == "/endless" -> exchange.sending(CHUNKED) {
                while (closing.count > 0L) write(file)
            }
            else -> exchange.sendResponseHeaders(NOT_FOUND, -1)
        }
    }

    private fun HttpExchange.redirect(to: String) {
        responseHeaders.add("Location", to)
        sendResponseHeaders(FOUND, -1)
    }

    // A body sent by [send]; the game letting go of it while it is sent is [abandoned].
    private fun HttpExchange.sending(length: Long, send: OutputStream.() -> Unit) {
        sendResponseHeaders(OK, length)
        try {
            responseBody.send()
        } catch (_: IOException) {
            abandoned.countDown()
        }
    }

    private fun goQuiet() {
        stalled.countDown()
        closing.await()
    }

    override fun close() {
        closing.countDown()
        server.stop(0)
        handlers.shutdownNow()
    }
}

private const val OK = 200
private const val FOUND = 302
private const val NOT_FOUND = 404
private const val STALLING_AFTER = 10
private const val TRICKLING_EVERY_MS = 50L
private const val CHUNKED = 0L
private const val DELAYED_MS = 1000L
