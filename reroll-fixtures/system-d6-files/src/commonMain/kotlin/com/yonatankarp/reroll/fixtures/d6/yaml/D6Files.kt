package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Entry
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val RISKS = Risk.entries.associateBy { it.name.lowercase() }

/**
 * How the d6 rule system is read from YAML files: its foes and tricks, and its parts of an adventure. Each is a map
 * of the keys d6 knows, read in the order it lists them, and of no other key but in an encounter, which may hold
 * keys of the story's. A foe has a `name` and a `menace` from 1 to 6, and a `trick` it may play; a trick, a `name`.
 * Every entry has its `id` and may name what it `replaces`; it may also name an older edition's entry it reprints and
 * the library headings it describes, each checked and not kept, since nothing d6 plays reads them; nor is a name
 * kept. A foe's menace is checked and told as not played yet, since no rule of d6 reads it. An entry that plays as
 * another (`playsAs`) reaches d6 only once the reader has filled it from that entry, which the reader has found by
 * that name, so here it is checked only as text.
 */
object D6Files : SystemFiles<D6Entry>, StoryFiles<GainLuck, HasLuck, D6Check, D6Encounter> {
    // A rules plugin's rulings are lore of a world kind, which d6 does not read.
    override val leftUnread: Set<String> = setOf("rulings")

    override fun entry(folder: String, item: Yaml): Decoded<D6Entry> = when (folder) {
        "foes" -> Keys.entry(item) {
            val (id, replaces) = base()
            required("name", Values.text)
            readNotPlayed("menace", Values.whole(least = 1, most = 6))
            val trick = optional("trick", Values.contentId)
            id?.let { D6Entry.Foe(it, replaces, trick) }
        }
        "tricks" -> Keys.entry(item) {
            val (id, replaces) = base()
            required("name", Values.text)
            id?.let { D6Entry.Trick(it, replaces) }
        }
        // The adapter hands over only the folders d6 names, so another is no entry of d6's and this is never reached.
        else -> Decoded.Refused(listOf(Flaw("", Problem.NoSuchKind(D6System.definition.contentKinds.keys.toList()))))
    }

    override fun effect(name: String, args: Yaml): Decoded<GainLuck>? = when (name) {
        "d6:gainLuck" -> Keys.entry(args) { required("amount", Values.whole(least = 1))?.let(::GainLuck) }
        else -> null
    }

    override fun predicate(name: String, args: Yaml): Decoded<HasLuck>? = when (name) {
        "d6:hasLuck" -> Keys.entry(args) { required("atLeast", Values.whole(least = 1))?.let(::HasLuck) }
        else -> null
    }

    override fun check(check: Yaml): Decoded<D6Check> =
        Keys.entry(check) { required("risk", Values.oneOf(RISKS))?.let(::D6Check) }

    // An encounter's id names it, so one of nothing or of spaces only is refused rather than built.
    // Its keys besides d6's are the story's, left to the story's reader.
    override fun encounter(encounter: Yaml.Mapping): Decoded<D6Encounter> = Keys.entry(encounter) {
        val id = required("id", Values.text)?.let { text -> text.takeIf { it.isNotBlank() } ?: refuse("id", Problem.Blank) }
        val foes = required("foes", oneOrMore(Values.contentId))
        leaveTheRest()
        if (id != null && foes != null) D6Encounter(Encounter.Id(id), foes) else null
    }

    // A key read and checked as a required one is, and told as a piece d6 does not play yet.
    private fun <T> Keys.readNotPlayed(key: String, reads: Reads<T>) {
        required(key, reads)
        tellAt(key, key)
    }

    // A list of one item or more; empty text in its place is told it is too short as well, as the story's lists are.
    private fun <T> oneOrMore(item: Reads<T>): Reads<List<T>> = { value, at, found ->
        Values.list(item, atLeastOne = true)(value, at, found).also {
            if (value is Yaml.Text && value.text.isEmpty()) found.flaws += Flaw(at, Problem.TooShort(1))
        }
    }

    // What every entry may write before its kind's own keys: its id, and what it replaces.
    private fun Keys.base(): Pair<ContentId?, ContentId?> {
        val id = required("id", Values.contentId)
        val replaces = optional("replaces", Values.contentId)
        optional("playsAs", Values.text)
        optional("reprint", Values.contentId)
        optional("library", Values.list(Values.text))
        return id to replaces
    }
}
