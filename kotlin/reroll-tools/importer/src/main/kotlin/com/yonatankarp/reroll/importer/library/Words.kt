package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.importer.page.JsRegex
import java.text.Normalizer

private val word = JsRegex("""[\p{L}\p{N}][\p{L}\p{N}'’-]*""", "gu")
internal val headingLines = JsRegex("""^#+ .*$""", "gm")
private val accents = JsRegex("[̀-ͯ]", "g")
private val notSlug = JsRegex("[^a-z0-9]+", "g")
private val outerDashes = JsRegex("^-|-$", "g")

/** The words in [text]: each run of letters and digits, with the apostrophes and hyphens inside it. */
fun wordCount(text: String): Int = word.regex.findAll(text).count()

/** A section's file name from its heading: lower-case ASCII letters and digits, dashes between, at most 48, or `section`. */
fun slugOf(text: String): String {
    val plain = accents.replace(Normalizer.normalize(text, Normalizer.Form.NFKD), "").lowercase()
    return outerDashes.replace(notSlug.replace(plain, "-"), "").take(48).ifEmpty { "section" }
}
