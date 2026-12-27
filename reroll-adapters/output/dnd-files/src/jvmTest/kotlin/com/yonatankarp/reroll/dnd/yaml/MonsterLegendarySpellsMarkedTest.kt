package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// Every srd52 legendary option whose printed line casts a spell, under whatever name, writes `spell: true`, so whatever
// keeps a creature from casting spells keeps it from taking that option; no other option writes it. And every option
// whose printed line says it can't be taken again until the monster's next turn writes `oncePerRound: true`, no other.

// Each legendary option of the srd's stat blocks, as `<monster id>#<option name>`, to its written keys and its line in
// the stat block's printed text.
private fun legendaryOptions(): Map<String, Pair<Yaml.Mapping, String>> {
    val monsters = readYaml(SRD52.resolve("monsters/srd.yaml").readText()) as Yaml.Sequence
    return monsters.items.filterIsInstance<Yaml.Mapping>().flatMap { monster ->
        val id = (monster["id"] as Yaml.Text).text
        val lines = (monster["text"] as? Yaml.Text)?.text.orEmpty().lines()
        val options = ((monster["legendary"] as? Yaml.Mapping)?.get("actions") as? Yaml.Sequence)?.items.orEmpty()
        options.filterIsInstance<Yaml.Mapping>().map { option ->
            val name = (option["name"] as Yaml.Text).text
            "$id#$name" to (option to lines.single { it.startsWith("$name.") })
        }
    }.toMap()
}

// A printed line saying the option can't be taken again until the start of the monster's next turn.
private val ONCE_LIMITED = Regex("can[’']t take this action again")

class MonsterLegendarySpellsMarkedTest {
    @Test
    fun `every srd legendary option printed as casting a spell is marked as one, and no other`() {
        // Given: Frightful Presence on four dragons, Cloaked Flight, Sonic Boom, Blazing Light, Guiding Light, Mind Jolt,
        // Mind Invasion, Commanding Presence, Fiery Rays and Chill on two or four, and the lich's, mummy lord's and
        // vampire's spells
        val options = legendaryOptions()
        val expected = options.filterValues { (_, line) -> line.contains(" cast") }.keys to 27

        // When
        val marked = options.filterValues { (option, _) -> option["spell"] == Yaml.TrueOrFalse(true) }.keys
        val actual = marked to marked.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every srd legendary option printed as not taken again before the monster's next turn is taken once a round, and no other`() {
        // Given
        val options = legendaryOptions()
        val expected = options.filterValues { (_, line) -> ONCE_LIMITED.containsMatchIn(line) }.keys

        // When
        val actual = options.filterValues { (option, _) -> option["oncePerRound"] == Yaml.TrueOrFalse(true) }.keys

        // Then
        assertEquals(expected, actual)
    }
}
