package com.yonatankarp.reroll.fidelity

import com.yonatankarp.reroll.yaml.library.CoverageReport
import com.yonatankarp.reroll.yaml.library.Verdict

/**
 * The [report]'s headings and entities as one line of JSON, for the text check: each book with its edition and every
 * heading of its library, with its file, level, words, body, verdict (`linked`, `structural` or `missing`), the
 * entity it is told as or null and every entity it is linked to, that one first, then every entity with its plugin,
 * book, kind and the library headings it names.
 */
fun headingsJson(report: CoverageReport): String {
    val books = report.books.joinToString(",") { book ->
        val headings = book.verdicts.joinToString(",") { verdict ->
            val heading = verdict.heading
            val (status, linked) = when (verdict) {
                is Verdict.Linked -> "linked" to verdict.entities.map { quoted(it.id) }
                is Verdict.Structural -> "structural" to emptyList()
                is Verdict.Missing -> "missing" to emptyList()
            }
            "{\"id\":${quoted(heading.id)},\"file\":${quoted(heading.file)},\"level\":${heading.level}," +
                "\"text\":${quoted(heading.text)},\"body\":${quoted(heading.body)},\"status\":\"$status\"," +
                "\"entity\":${linked.firstOrNull() ?: "null"},\"entities\":[${linked.joinToString(",")}]}"
        }
        "{\"book\":${quoted(book.book)},\"edition\":${quoted(book.edition)},\"headings\":[$headings]}"
    }
    val entities = report.entities.joinToString(",") { entity ->
        "{\"id\":${quoted(entity.id)},\"plugin\":${quoted(entity.plugin)},\"book\":${quoted(entity.ofBook)}," +
            "\"kind\":${quoted(entity.kind)},\"library\":[${entity.library.joinToString(",", transform = ::quoted)}]}"
    }
    return "{\"books\":[$books],\"entities\":[$entities]}"
}
