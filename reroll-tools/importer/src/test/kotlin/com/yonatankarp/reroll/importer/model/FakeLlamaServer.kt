package com.yonatankarp.reroll.importer.model

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

/**
 * A llama-server on this machine that answers every request with [reply] under [status], after [delayMillis], keeping
 * the path, body and `Upgrade` header of the last request it was sent. Closed, it stops.
 */
class FakeLlamaServer(private val reply: String, private val status: Int = 200, private val delayMillis: Long = 0) : AutoCloseable {
    var path: String? = null
        private set
    var body: String? = null
        private set
    var upgrade: String? = null
        private set

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { exchange ->
            path = exchange.requestURI.path
            body = exchange.requestBody.readBytes().decodeToString()
            upgrade = exchange.requestHeaders.getFirst("Upgrade")
            Thread.sleep(delayMillis)
            val bytes = reply.encodeToByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        start()
    }

    val url = "http://127.0.0.1:${server.address.port}"

    override fun close() = server.stop(0)
}
