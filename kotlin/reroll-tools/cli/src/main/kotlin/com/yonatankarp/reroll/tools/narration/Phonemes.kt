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
    // Without a line end, espeak-ng drops the last letter it reads from stdin ("roses" read as "rose").
    process.outputStream.use { it.write("$text\n".toByteArray()) }
    val spoken = process.inputStream.readBytes().decodeToString()
    val code = process.waitFor()
    if (code != 0) throw ToolError("espeak-ng, needed to read text aloud, exited with $code")
    // --ipa=3 joins a sound's letters with a zero-width joiner, which the model has no token for.
    return spoken.replace("\u200d", "").trim().replace(Regex("\\s+"), " ")
}

// JavaScript's \s, which takes in the spaces Java's leaves out.
internal const val SPACE = "\\p{IsWhite_Space}"

private val NUMBER = Regex("\\d*\\.\\d+|\\b\\d{4}s?\\b|(?<!:)\\b(?:[1-9]|1[0-2]):[0-5]\\d\\b(?!:)")
private val MONEY = Regex(
    "[$£]\\d+(?:\\.\\d+)?(?: hundred| thousand| (?:[bm]|tr)illion)*\\b|[$£]\\d+\\.\\d\\d?\\b",
    RegexOption.IGNORE_CASE,
)
private val POINT = Regex("\\d*\\.\\d+")

// A time as said ("3 oh 5", "3 o'clock") and a year ("19 84", "19 hundred"); anything else as it is.
private fun saidNumber(number: String): String {
    if ('.' in number) return number
    if (':' in number) {
        val (hours, minutes) = number.split(':').map(String::toInt)
        return if (minutes == 0) "$hours o'clock" else if (minutes < 10) "$hours oh $minutes" else "$hours $minutes"
    }
    val year = number.take(4).toInt()
    if (year < 1100 || year % 1000 < 10) return number
    val century = number.take(2)
    val rest = number.substring(2, 4).toInt()
    val plural = if (number.endsWith("s")) "s" else ""
    if (year % 1000 in 100..999) {
        if (rest == 0) return "$century hundred$plural"
        if (rest < 10) return "$century oh $rest$plural"
    }
    return "$century $rest$plural"
}

private fun saidMoney(money: String): String {
    val unit = if (money[0] == '$') "dollar" else "pound"
    val amount = money.substring(1)
    if (amount.toDoubleOrNull() == null) return "$amount ${unit}s"
    if ('.' !in amount) return "$amount $unit${if (amount == "1") "" else "s"}"
    val (whole, part) = amount.split('.')
    val cents = part.padEnd(2, '0').toInt()
    val small = if (money[0] == '$') if (cents == 1) "cent" else "cents" else if (cents == 1) "penny" else "pence"
    return "$whole $unit${if (whole == "1") "" else "s"} and $cents $small"
}

/** [text] as kokoro-js normalises it before it is turned into phonemes: quotes, titles, numbers, money and letters. */
fun normalisedText(text: String): String = text
    .replace(Regex("[‘’]"), "'").replace("«", "“").replace("»", "”").replace(Regex("[“”]"), "\"")
    .replace("(", "«").replace(")", "»")
    .replace("、", ", ").replace("。", ". ").replace("！", "! ").replace("，", ", ").replace("：", ": ")
    .replace("；", "; ").replace("？", "? ")
    .replace(Regex("[$SPACE&&[^ \n]]"), " ")
    .replaceFirst(Regex("  +"), " ")
    .replace(Regex("(?<=\n) +(?=\n)"), "")
    .replace(Regex("\\bD[Rr]\\.(?= [A-Z])"), "Doctor")
    .replace(Regex("\\b(?:Mr\\.|MR\\.(?= [A-Z]))"), "Mister")
    .replace(Regex("\\b(?:Ms\\.|MS\\.(?= [A-Z]))"), "Miss")
    .replace(Regex("\\b(?:Mrs\\.|MRS\\.(?= [A-Z]))"), "Mrs")
    .replace(Regex("\\betc\\.(?! [A-Z])", RegexOption.IGNORE_CASE), "etc")
    .replace(Regex("\\b(y)eah?\\b", RegexOption.IGNORE_CASE), "$1e'a")
    .replace(NUMBER) { saidNumber(it.value) }
    .replace(Regex("(?<=\\d),(?=\\d)"), "")
    .replace(MONEY) { saidMoney(it.value) }
    .replace(POINT) { point -> point.value.split('.').let { (whole, part) -> "$whole point ${part.toList().joinToString(" ")}" } }
    .replace(Regex("(?<=\\d)-(?=\\d)"), " to ")
    .replace(Regex("(?<=\\d)S"), " S")
    .replace(Regex("(?<=[BCDFGHJ-NP-TV-Z])'?s\\b"), "'S")
    .replace(Regex("(?<=X')S\\b"), "s")
    .replace(Regex("(?:[A-Za-z]\\.){2,} [a-z]")) { it.value.replace('.', '-') }
    .replace(Regex("(?<=[A-Z])\\.(?=[A-Z])", RegexOption.IGNORE_CASE), "-")
    .trim()

/** The phonemes of [text] as kokoro-js hands them to the model, punctuation kept. */
fun phonemes(text: String, american: Boolean, speak: (String, String) -> String = { words, language -> espeak(words, language) }): String {
    val language = if (american) "en-us" else "en"
    val plain = normalisedText(text)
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
