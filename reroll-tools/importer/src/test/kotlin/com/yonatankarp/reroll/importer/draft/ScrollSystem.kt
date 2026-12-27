package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.json.jsonLine
import com.yonatankarp.reroll.importer.value.Value

/** A scroll as a book's text gives it, one a line: `<name>: <words>`, which cannot be drafted with no words. */
class ScrollSource(override val name: String, val words: String, override val text: String) : ImportSource {
    override val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "-")
    override val problem = "no words".takeIf { words.isEmpty() }
}

/**
 * A rule system made up for the tests, which drafts scrolls: an encoding or a model gives a scroll its power, a reviewed scroll
 * with the same words lends its automation, and its reader refuses a name longer than twelve letters and words with a
 * number in them.
 */
class ScrollSystem : ImportSystem {
    override val id = "scrolls-fixture"

    override val parsers: Map<String, HtmlParser> = emptyMap()

    override val importKinds: Map<String, ImportKind<*>> = mapOf("scrolls" to ScrollKind)

    override fun refusals(folder: String, entry: Value): List<String> {
        val scroll = entry as? Value.Mapping
        val name = (scroll?.get("name") as? Value.Text)?.text.orEmpty()
        val words = (scroll?.get("text") as? Value.Text)?.text.orEmpty()
        return listOfNotNull(
            "a name longer than twelve letters".takeIf { name.length > 12 },
            "a text with a number".takeIf { words.any(Char::isDigit) },
        )
    }
}

private object ScrollKind : ImportKind<ScrollSource> {
    override val idPrefix = "scroll"

    override fun split(text: String): List<ScrollSource> = text.lines().filter(String::isNotBlank).map { line ->
        ScrollSource(line.substringBefore(":"), line.substringAfter(":").trim(), line)
    }

    override fun validateProvided(encoding: Value, source: ScrollSource): Checked =
        if ((encoding as? Value.Mapping)?.get("power") is Value.Number) {
            Checked.Passed(encoding)
        } else {
            Checked.Rejected(listOf("A power must be a number.", "A scroll needs its power.").map(Checked::Problem))
        }

    // A model is asked a scroll's power; a power of more than nothing is reviewed, a verdict of `{ok: true}` passing it
    // and one with a problem telling it.
    override fun job(source: ScrollSource) = ModelJob(
        system = "You write a scroll's power.",
        prompt = "Scroll: ${source.name}\n${source.words}",
        schema = Value.Mapping(listOf("type" to Value.Text("object"), "properties" to Value.Mapping(listOf("power" to Value.Mapping(listOf("type" to Value.Text("number"))))))),
        maxTokens = 64,
        validate = { validateProvided(it, source) },
        review = JobReview(
            name = "mechanics",
            system = "You check a scroll's power.",
            schema = Value.Mapping(listOf("type" to Value.Text("object"))),
            applies = { (((it as? Value.Mapping)?.get("power") as? Value.Number)?.number ?: 0.0) > 0 },
            prompt = { "Is ${jsonLine(it)} right for ${source.name}?" },
            judge = { verdict ->
                val read = verdict as? Value.Mapping
                val problem = read?.get("problem") as? Value.Text
                when {
                    read?.get("ok") == Value.Flag(true) -> Verdict.Passed
                    problem != null -> Verdict.Problem(problem.text)
                    else -> Verdict.Unreadable
                }
            },
        ),
    )

    override fun matchesReference(source: ScrollSource, reference: Value): Boolean =
        ((reference as? Value.Mapping)?.get("text") as? Value.Text)?.text == source.words

    override fun build(source: ScrollSource, draft: Value?, reference: Value?, plugin: String, knownIds: List<String>): Built {
        val reviewed = reference as? Value.Mapping
        val automation = reviewed?.get("automation") ?: Value.Text(if (draft != null) "partial" else "text")
        val power = (draft as? Value.Mapping)?.get("power")
        val entry = listOf(
            "id" to Value.Text("$plugin:scroll/${source.slug}"),
            "name" to Value.Text(source.name),
            "text" to Value.Text(source.words),
            "automation" to automation,
        ) + listOfNotNull(power?.let { "power" to it })
        return Built(Value.Mapping(entry), listOfNotNull(reviewed?.let { "mechanics reused from ${(it["id"] as? Value.Text)?.text}" }), reused = reviewed != null)
    }
}
