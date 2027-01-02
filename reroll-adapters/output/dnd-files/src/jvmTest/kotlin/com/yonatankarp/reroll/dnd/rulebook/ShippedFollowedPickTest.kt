package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// A Druid of the shipped content, by the variant it took of Elemental Fury at level 7, whose pick Improved Elemental Fury
// follows at level 15: only Potent Spellcasting's adds 300 feet to a Druid cantrip.
class ShippedFollowedPickTest {
    private val druid = goblinAmbushRulebook.classes.single { it.id.toString() == "srd52:class/druid" }

    // How many cantrip riders with a range a Druid of [level] has, having picked the variant [id] at level 7 and nothing else.
    private fun longerRiders(id: String, level: Int): Int {
        val fury = druid.choicesAt(Level.of(7)).filterIsInstance<CharacterClass.Choice.Variant>().single().feature
        val picked = CharacterBuild.Answer.Variant(fury.variants.single { it.id == id })
        val levels = List(level) { CharacterBuild.LevelEntry(druid, if (it + 1 == 7) listOf(picked) else emptyList()) }
        val someone = SHIPPED_WIZARD.build
        return CharacterBuild.of(someone.base, someone.species, someone.background, someone.backgroundIncrease, levels).built()
            .passives.filterIsInstance<Passive.CantripRider>().count { it.range != null }
    }

    @Test
    fun `improved elemental fury lengthens a cantrip only for a druid who picked potent spellcasting`() {
        // Given
        val expected = mapOf(
            ("potent-spellcasting" to 14) to 0, ("potent-spellcasting" to 15) to 1,
            ("primal-strike" to 14) to 0, ("primal-strike" to 15) to 0,
        )

        // When
        val actual = expected.mapValues { (row, _) -> longerRiders(row.first, row.second) }

        // Then
        assertEquals(expected, actual)
    }
}
