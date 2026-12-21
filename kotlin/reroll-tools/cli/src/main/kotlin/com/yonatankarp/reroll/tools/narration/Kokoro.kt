package com.yonatankarp.reroll.tools.narration

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import com.yonatankarp.reroll.tools.ToolError
import com.yonatankarp.reroll.tools.yamlDocument
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.io.path.readBytes

private val SENTENCE_END = Regex("(?<=[.!?…])\\s+")
private const val MOST_TOKENS = 510
private const val STYLE = 256

/** Kokoro-82M on the CPU, a sentence at a time. */
class KokoroSynthesizer(private val files: ModelFiles) : SpeechSynthesizer {
    private fun file(name: String) = files.ensure(KOKORO_FILES.first { it.name == name })

    private val environment by lazy { OrtEnvironment.getEnvironment() }
    private val session by lazy { environment.createSession(file("onnx/model_quantized.onnx").toString()) }

    // The tokenizer is JSON, which the document reader reads as it is.
    private val vocabulary by lazy {
        val bad = ToolError("The model's tokenizer.json has no vocabulary")
        val tokenizer = yamlDocument(file("tokenizer.json")) as? Map<*, *>
        val vocab = (tokenizer?.get("model") as? Map<*, *>)?.get("vocab") as? Map<*, *> ?: throw bad
        vocab.entries.associate { it.key.toString() to ((it.value as? Number)?.toLong() ?: throw bad) }
    }

    override fun read(text: String, voice: String): FloatArray {
        val styles = ByteBuffer.wrap(file("voices/$voice.bin").readBytes()).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
        val parts = text.split(SENTENCE_END).filter { it.isNotBlank() }.flatMap { sentence ->
            phonemes(sentence, voice.startsWith("a"))
                .mapNotNull { vocabulary[it.toString()] }
                .chunked(MOST_TOKENS)
                .map { spoken(it, styles) }
        }
        val all = FloatArray(parts.sumOf { it.size })
        var at = 0
        for (part in parts) {
            part.copyInto(all, at)
            at += part.size
        }
        return all
    }

    private fun spoken(tokens: List<Long>, styles: FloatBuffer): FloatArray {
        val ids = longArrayOf(0) + tokens.toLongArray() + longArrayOf(0)
        val style = FloatArray(STYLE)
        styles.duplicate().position(STYLE * minOf(tokens.size, MOST_TOKENS - 1)).get(style)
        val inputs = mapOf(
            "input_ids" to OnnxTensor.createTensor(environment, LongBuffer.wrap(ids), longArrayOf(1, ids.size.toLong())),
            "style" to OnnxTensor.createTensor(environment, FloatBuffer.wrap(style), longArrayOf(1, STYLE.toLong())),
            "speed" to OnnxTensor.createTensor(environment, FloatBuffer.wrap(floatArrayOf(1f)), longArrayOf(1)),
        )
        return try {
            session.run(inputs).use { result ->
                val audio = (result.get(0) as? OnnxTensor)?.floatBuffer ?: throw ToolError("The model gave no audio")
                FloatArray(audio.remaining()).also { audio.duplicate().get(it) }
            }
        } finally {
            inputs.values.forEach { it.close() }
        }
    }
}
