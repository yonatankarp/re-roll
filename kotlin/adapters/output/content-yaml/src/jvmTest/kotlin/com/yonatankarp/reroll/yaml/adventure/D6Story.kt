package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

private val RISKS = listOf("low", "high")

// A key of any part that the stand-in reads and does not play yet.
private const val LATER = "later"

/**
 * The adapter tests' stand-in for d6's own reader of its parts of an adventure (`D6Files`, which the adapter's tests do
 * not depend on), recording what it is asked. It reads them as d6 does: `d6:gainLuck` with a whole `amount` of 1 or more,
 * `d6:hasLuck` with a whole `atLeast` of 1 or more, a check of a `risk` that is `low` or `high`, each a map of that
 * key alone; and an encounter of an `id` and `foes`, a list of one content id or more, whatever else it holds. Any of
 * them may also hold a key `later`, which it reads and does not play yet, and tells so. It records each part it is
 * asked for: an effect and a predicate by name, a check, an encounter by its id, or by what
 * stands in the id's place, and the keys it is handed.
 */
internal class D6Story : StoryFiles<GainLuck, HasLuck, D6Check, D6Encounter> {
    val asked = mutableListOf<String>()

    override fun effect(name: String, args: Yaml): Decoded<GainLuck>? {
        asked += "effect $name"
        if (name != "d6:gainLuck") return null
        return atLeastOne(args, "amount", ::GainLuck)
    }

    override fun predicate(name: String, args: Yaml): Decoded<HasLuck>? {
        asked += "predicate $name"
        if (name != "d6:hasLuck") return null
        return atLeastOne(args, "atLeast", ::HasLuck)
    }

    override fun check(check: Yaml): Decoded<D6Check> {
        asked += "check"
        val map = check.asMap() ?: return refused("", Problem.WrongShape(Shape.Map, check.shape))
        val risk = map["risk"]?.asText()?.takeIf { it in RISKS }
        val flaws = listOfNotNull(
            Flaw("risk", Problem.NotOneOf(RISKS)).takeIf { risk == null },
            unknown(map, listOf("risk")),
        )
        return if (risk == null || flaws.isNotEmpty()) Decoded.Refused(flaws)
        else Decoded.Read(D6Check(Risk.entries.first { it.name.lowercase() == risk }), later(map))
    }

    override fun encounter(encounter: Yaml.Mapping): Decoded<D6Encounter> {
        val id = encounter["id"]?.asText()
        val keys = encounter.entries.joinToString(",") { it.first }
        asked += "encounter ${id ?: encounter["id"]?.shape?.word ?: Shape.Absent.word} $keys"
        val flaws = mutableListOf<Flaw>()
        if (id == null) flaws += Flaw("id", Problem.WrongShape(Shape.Text, encounter["id"]?.shape ?: Shape.Absent))
        // An encounter's id names it, so one of spaces only is refused rather than built.
        if (id != null && id.isBlank()) flaws += Flaw("id", Problem.Blank)
        val foes = encounter["foes"]
        val items = foes?.asList()
        if (items == null) flaws += Flaw("foes", Problem.WrongShape(Shape.List, foes?.shape ?: Shape.Absent))
        val read = items.orEmpty().mapIndexedNotNull { place, foe ->
            val text = foe.asText()
            if (text == null) null.also { flaws += Flaw("foes.$place", Problem.WrongShape(Shape.Text, foe.shape)) }
            else ContentId.parse(text) ?: null.also { flaws += Flaw("foes.$place", Problem.NotContentId) }
        }
        if (items != null && items.isEmpty()) flaws += Flaw("foes", Problem.TooFew(1))
        return if (id == null || flaws.isNotEmpty()) Decoded.Refused(flaws)
        else Decoded.Read(D6Encounter(Encounter.Id(id), read), later(encounter))
    }

    // A map of [key] alone, a whole number of 1 or more.
    private fun <T> atLeastOne(args: Yaml, key: String, make: (Int) -> T): Decoded<T> {
        val map = args.asMap() ?: return refused("", Problem.WrongShape(Shape.Map, args.shape))
        val value = map[key]
        val number = value?.asNumber()
        val flaw = when {
            number == null -> Flaw(key, Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent))
            value.shape != Shape.Number -> Flaw(key, Problem.WrongShape(Shape.Number, value.shape))
            number % 1.0 != 0.0 -> Flaw(key, Problem.NotWhole)
            number < 1 -> Flaw(key, Problem.TooSmall(1))
            else -> null
        }
        val flaws = listOfNotNull(flaw, unknown(map, listOf(key)))
        return if (number == null || flaws.isNotEmpty()) Decoded.Refused(flaws)
        else Decoded.Read(make(number.toInt()), later(map))
    }

    private fun unknown(map: Yaml.Mapping, keys: List<String>): Flaw? =
        map.entries.map { it.first }.filter { it !in keys + LATER }.takeIf { it.isNotEmpty() }
            ?.let { Flaw("", Problem.UnknownKeys(it)) }

    private fun later(map: Yaml.Mapping): List<NotPlayedYet> = listOfNotNull(map[LATER]?.let { NotPlayedYet(LATER, LATER) })

    private fun refused(at: String, problem: Problem) = Decoded.Refused(listOf(Flaw(at, problem)))
}

private fun Yaml.asMap(): Yaml.Mapping? = when (this) {
    is Yaml.Mapping -> this
    is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

private fun Yaml.asList(): List<Yaml>? = when (this) {
    is Yaml.Sequence -> items
    is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

private fun Yaml.asText(): String? = when (this) {
    is Yaml.Text -> text
    is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

private fun Yaml.asNumber(): Double? = when (this) {
    is Yaml.Number -> value
    is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}
