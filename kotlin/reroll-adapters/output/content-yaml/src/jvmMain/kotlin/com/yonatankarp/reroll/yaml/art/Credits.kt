package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import java.net.URI
import java.net.URISyntaxException

/** The file a plugin credits the pictures and sounds it holds in. */
internal const val CREDITS = "assets/credits.json"

/** The keys a credit may hold, each of them text. */
private val KEYS = listOf("file", "title", "author", "source", "licence", "changes")

/** A file a credit names: its bare name in `assets/`, with no folder. */
private val BARE = Regex("""^[^/\\]+$""")

/**
 * What a plugin's credits say: the [Read.credits], or the first flaw that keeps them from being a list of credits, each
 * a map of the file, a title, an author, the source's address and one of the licences that let it ship, and what was
 * changed in it, if anything.
 */
internal sealed interface Credits {
    class Read(val credits: List<Credit>) : Credits

    /** The first [problem], [at] its place, as `2.licence`; "" for the whole of them. */
    class Malformed(val at: String, val problem: String) : Credits

    /**
     * The credit of a [file], a bare name in `assets/`: its [title], [author], [source] and [licence], and the
     * [changes] made to it, if any, told in one [line] as About gives it.
     */
    class Credit(val file: String, val title: String, val author: String, val source: String, val licence: Licence, val changes: String?) {
        val line: String get() = "“$title” by $author (${licence.words}), $source${changes?.let { "; $it" }.orEmpty()}"
    }

    /** A licence a picture or a sound may be shipped under: as a credit [written] it, and in the [words] About uses. */
    enum class Licence(val written: String, val words: String) {
        Cc0("CC0-1.0", "CC0 1.0"),
        CcBy3("CC-BY-3.0", "CC BY 3.0"),
        CcBy4("CC-BY-4.0", "CC BY 4.0"),
        PublicDomain("PD", "public domain"),
    }

    companion object {
        fun of(credits: Yaml?): Credits {
            val items = credits?.sequence() ?: return Malformed("", "isn't a list of credits")
            return Read(
                items.mapIndexed { place, item ->
                    val credit = item.mapping() ?: return Malformed("$place", "isn't a credit")
                    flawOf(credit)?.let { (key, problem) -> return Malformed("$place.$key", problem) }
                    credit.entries.firstOrNull { it.first !in KEYS }?.let { return Malformed("$place", "unrecognized key \"${it.first}\"") }
                    fun text(key: String) = credit[key]?.text()
                    Credit(
                        text("file").orEmpty(), text("title").orEmpty(), text("author").orEmpty(), text("source").orEmpty(),
                        Licence.entries.first { it.written == text("licence") }, text("changes"),
                    )
                },
            )
        }
    }
}

// The first key of [credit] whose value is wrong, and what is wrong with it, or null when none is.
private fun flawOf(credit: Yaml.Mapping): Pair<String, String>? {
    for (key in KEYS) {
        val value = credit[key]
        if (value == null && key == "changes") continue
        val text = value?.text() ?: return key to "isn't text"
        val problem = when (key) {
            "file" -> "must be a bare file name".takeUnless { BARE.matches(text) }
            "source" -> "isn't an address".takeUnless { isAddress(text) }
            "licence" -> "must be one of ${Credits.Licence.entries.joinToString(", ") { it.written }}".takeIf { Credits.Licence.entries.none { it.written == text } }
            else -> "can't be empty".takeIf { text.isEmpty() }
        }
        if (problem != null) return key to problem
    }
    return null
}

private fun isAddress(text: String): Boolean = try {
    URI(text).scheme != null
} catch (_: URISyntaxException) {
    false
}
