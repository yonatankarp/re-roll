package com.yonatankarp.reroll.github.release

import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI

/**
 * A releases page on this machine, as GitHub's answers it: each of [files] under /download/<name>, and the newest
 * release's files reached through /latest/<name>, which redirects there as GitHub's latest download link does. Any
 * other path answers 404. Closed by [close].
 */
internal class ReleasePage(private val files: Map<String, ByteArray>) : AutoCloseable {
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/") { exchange ->
            val path = exchange.requestURI.path
            val name = path.substringAfterLast('/')
            val file = files[name]
            when {
                path.startsWith("/latest/") && file != null -> {
                    exchange.responseHeaders.add("Location", "/download/$name")
                    exchange.sendResponseHeaders(FOUND, -1)
                }
                path.startsWith("/download/") && file != null -> {
                    exchange.sendResponseHeaders(OK, file.size.toLong())
                    exchange.responseBody.use { it.write(file) }
                }
                else -> exchange.sendResponseHeaders(NOT_FOUND, -1)
            }
            exchange.close()
        }
        start()
    }

    /** Where [path] is on this page. */
    fun at(path: String): URI = URI.create("http://127.0.0.1:${server.address.port}$path")

    override fun close() = server.stop(0)
}

private const val OK = 200
private const val FOUND = 302
private const val NOT_FOUND = 404
