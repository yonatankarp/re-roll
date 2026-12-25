package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// Every srd52 legendary option whose printed line casts a spell, under whatever name, writes `spell: true`, so whatever
// keeps a creature from casting spells keeps it from taking that option; no other option writes it.

// Each legendary option of the srd's stat blocks, as `<monster id>#<option name>`, to whether it writes `spell: true`
// and whether the stat block's printed text says it casts a spell.
private fun legendaryOptions(): Map<String, Pair<Boolean, Boolean>> {
    val monsters = readYaml(SRD52.resolve("monsters/srd.yaml").readText()) as Yaml.Sequence
    return monsters.items.filterIsInstance<Yaml.Mapping>().flatMap { monster ->
        val id = (monster["id"] as Yaml.Text).text
        val lines = (monster["text"] as? Yaml.Text)?.text.orEmpty().lines()
        val options = ((monster["legendary"] as? Yaml.Mapping)?.get("actions") as? Yaml.Sequence)?.items.orEmpty()
        options.filterIsInstance<Yaml.Mapping>().map { option ->
            val name = (option["name"] as Yaml.Text).text
            val casts = lines.single { it.startsWith("$name.") }.contains(" cast")
            "$id#$name" to ((option["spell"] == Yaml.TrueOrFalse(true)) to casts)
        }
    }.toMap()
}

class MonsterLegendarySpellsMarkedTest {
    @Test
    fun `every srd legendary option printed as casting a spell is marked as one, and no other`() {
        // Given: Frightful Presence on four dragons, Cloaked Flight, Sonic Boom, Blazing Light, Guiding Light, Mind Jolt,
        // Mind Invasion, Commanding Presence, Fiery Rays and Chill on two or four, and the lich's, mummy lord's and
        // vampire's spells
        val options = legendaryOptions()
        val expected = options.filterValues { (_, casts) -> casts }.keys to 27

        // When
        val marked = options.filterValues { (spell, _) -> spell }.keys
        val actual = marked to marked.size

        // Then
        assertEquals(expected, actual)
    }
}
