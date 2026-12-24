package com.yonatankarp.reroll.tools.narration

import com.yonatankarp.reroll.tools.ToolError
import com.yonatankarp.reroll.tools.store.sha256
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteExisting
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes

private const val MODEL = "https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX/resolve"

// The same revision and hashes as the TypeScript narrator's engine/shell/kokoro-files.ts (tag ts-last).
private const val REVISION = "1939ad2a8e416c0acfeecc08a694d14ef25f2231"

data class ModelFile(val name: String, val url: String, val sha256: String)

private fun pinned(name: String, sha256: String) = ModelFile(name, "$MODEL/$REVISION/$name", sha256)

private fun voice(name: String, sha256: String) = ModelFile("voices/$name.bin", "$MODEL/main/voices/$name.bin", sha256)

val KOKORO_FILES = listOf(
    pinned("tokenizer.json", "77a02c8e164413299b4b4c403b14f8e0e1c1b727db4d46a09d6327b861060a34"),
    pinned("onnx/model_quantized.onnx", "fbae9257e1e05ffc727e951ef9b9c98418e6d79f1c9b6b13bd59f5c9028a1478"),
    voice("af_heart", "d583ccff3cdca2f7fae535cb998ac07e9fcb90f09737b9a41fa2734ec44a8f0b"),
    voice("bm_george", "c4b235a4c1f2cd3b939fed08b899ce9385638b763f7b73a59616c4fc9bd6c9bc"),
    voice("bf_emma", "669fe0647f9dd04fcab92f1439a40eeb4c8b4ab1f82e4996fe3d918ce4a63b73"),
)

/** The model's files in [cache], each checked against its pinned hash before use. */
class ModelFiles(private val cache: Path, private val out: (String) -> Unit, private val fetch: (String) -> ByteArray = ::download) {
    fun ensure(file: ModelFile): Path {
        val path = cache.resolve(file.name)
        if (path.exists()) {
            if (sha256(path.readBytes()) == file.sha256) return path
            out("Dropping $path, which doesn't match its pinned hash")
            path.deleteExisting()
        }
        val bytes = fetch(file.url)
        if (sha256(bytes) != file.sha256) throw ToolError("${file.name} doesn't match its pinned hash")
        path.parent.createDirectories()
        path.writeBytes(bytes)
        return path
    }
}

private fun download(url: String): ByteArray = try {
    val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
    val response = client.send(HttpRequest.newBuilder(URI(url)).build(), HttpResponse.BodyHandlers.ofByteArray())
    if (response.statusCode() != 200) throw ToolError("$url answered ${response.statusCode()}")
    response.body()
} catch (failed: IOException) {
    throw ToolError("Can't download $url: ${failed.message}")
}
