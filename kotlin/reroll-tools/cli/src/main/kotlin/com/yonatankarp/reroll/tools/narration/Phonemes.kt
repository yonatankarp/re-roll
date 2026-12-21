package com.yonatankarp.reroll.tools.narration

import com.yonatankarp.reroll.tools.ToolError
import java.io.IOException

private val PUNCTUATION = Regex("\\s*[;:,.!?¡¿—…\"«»“”(){}\\[\\]]+\\s*")

/** The IPA espeak-ng gives for [text] in [language]. */
fun espeak(text: String, language: String, program: String = "espeak-ng"): String {
    val process = try {
        ProcessBuilder(program, "-q", "--ipa=3", "-v", language, "--stdin")
            .redirectError(ProcessBuilder.Redirect.DISCARD).start()
    } catch (failed: IOException) {
        throw ToolError("espeak-ng is needed to read text aloud: ${failed.message}")
    }
    process.outputStream.use { it.write(text.toByteArray()) }
    val spoken = process.inputStream.readBytes().decodeToString()
    val code = process.waitFor()
    if (code != 0) throw ToolError("espeak-ng, needed to read text aloud, exited with $code")
    // --ipa=3 joins a sound's letters with a zero-width joiner, which the model has no token for.
    return spoken.replace("\u200d", "").trim().replace(Regex("\\s+"), " ")
}

/** The phonemes of [text] as kokoro-js hands them to the model, punctuation kept. */
fun phonemes(text: String, american: Boolean, speak: (String, String) -> String = { words, language -> espeak(words, language) }): String {
    val language = if (american) "en-us" else "en"
    val plain = text.replace('‘', '\'').replace('’', '\'').replace(Regex("\\s+"), " ").trim()
    val said = StringBuilder()
    var from = 0
    for (mark in PUNCTUATION.findAll(plain)) {
        if (mark.range.first > from) said.append(speak(plain.substring(from, mark.range.first), language))
        said.append(mark.value)
        from = mark.range.last + 1
    }
    if (from < plain.length) said.append(speak(plain.substring(from), language))
    val fixed = said.toString()
        .replace("kəkˈoːɹoʊ", "kˈoʊkəɹoʊ").replace("kəkˈɔːɹəʊ", "kˈəʊkəɹəʊ")
        .replace('ʲ', 'j').replace('r', 'ɹ').replace('x', 'k').replace('ɬ', 'l')
        .replace(Regex("(?<=[a-zɹː])(?=hˈʌndɹɪd)"), " ")
        .replace(Regex(" z(?=[;:,.!?¡¿—…\"«»“” ]|$)"), "z")
    return (if (american) fixed.replace(Regex("(?<=nˈaɪn)ti(?!ː)"), "di") else fixed).trim()
}
