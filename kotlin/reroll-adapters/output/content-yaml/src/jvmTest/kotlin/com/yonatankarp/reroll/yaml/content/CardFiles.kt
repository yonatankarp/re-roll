package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

private val KEYS = listOf("id", "replaces", "name", "links", "shiny")

/**
 * How the rule system "coins" reads a card or a token: a map of an `id`, a `replaces` that may be left out, a
 * `name`, and `links` and `shiny` that may be left out, and no other key, each checked in that order. It records each item it
 * is handed, as its folder and its name.
 */
internal class CardFiles : SystemFiles<Card> {
    val handed = mutableListOf<String>()

    override val leftUnread: Set<String> = setOf("rulings")

    override fun entry(folder: String, item: Yaml): Decoded<Card> {
        val map = when (item) {
            is Yaml.Mapping -> item
            is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> {
                handed += "$folder ${item.shape.word}"
                return Decoded.Refused(listOf(Flaw("", Problem.WrongShape(Shape.Map, item.shape))))
            }
        }
        val flaws = mutableListOf<Flaw>()
        val id = contentId("id", map["id"], flaws)
        val replaces = map["replaces"]?.let { contentId("replaces", it, flaws) }
        val name = text("name", map["name"], flaws)
        handed += "$folder ${name ?: "?"}"
        val links = map["links"]?.let { links(it, flaws) }.orEmpty()
        val shiny = map["shiny"]?.let { shiny(it, flaws) }
        val unknown = map.entries.map { it.first }.filter { it !in KEYS }
        if (unknown.isNotEmpty()) flaws += Flaw("", Problem.UnknownKeys(unknown))
        return if (id == null || name == null || flaws.isNotEmpty()) Decoded.Refused(flaws)
        else Decoded.Read(Card(id, replaces, name, links, shiny))
    }

    private fun links(value: Yaml, flaws: MutableList<Flaw>): List<ContentId> = when (value) {
        is Yaml.Sequence -> value.items.mapIndexedNotNull { place, link -> contentId("links.$place", link, flaws) }
        is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            emptyList<ContentId>().also { flaws += Flaw("links", Problem.WrongShape(Shape.List, value.shape)) }
    }

    private fun shiny(value: Yaml, flaws: MutableList<Flaw>): Boolean? = when (value) {
        is Yaml.TrueOrFalse -> value.value
        is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, Yaml.Nothing ->
            null.also { flaws += Flaw("shiny", Problem.WrongShape(Shape.TrueOrFalse, value.shape)) }
    }

    private fun contentId(at: String, value: Yaml?, flaws: MutableList<Flaw>): ContentId? {
        val text = text(at, value, flaws) ?: return null
        return ContentId.parse(text) ?: null.also { flaws += Flaw(at, Problem.NotContentId) }
    }

    private fun text(at: String, value: Yaml?, flaws: MutableList<Flaw>): String? = when (value) {
        is Yaml.Text -> value.text
        null -> null.also { flaws += Flaw(at, Problem.WrongShape(Shape.Text, Shape.Absent)) }
        is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { flaws += Flaw(at, Problem.WrongShape(Shape.Text, value.shape)) }
    }
}
