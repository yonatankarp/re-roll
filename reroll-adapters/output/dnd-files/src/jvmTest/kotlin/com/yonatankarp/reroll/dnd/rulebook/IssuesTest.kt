package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// What keeps the rules from playing a run is told to the author of what names it, or of the adventure.
class IssuesTest {
    private val adventure = PluginId.of("a")

    private fun toldOf(finding: Assembled.Finding) = Assembled.Refused(listOf(finding)).issues(adventure)

    @Test
    fun `what an entry names that does not play is told under the entry's plugin`() {
        // Given
        val finding = Assembled.Finding.NotPlayed(id("srd52:spell/fire-bolt"), id("srd52:class/wizard"))
        val expected = listOf(Issue("srd52", null, "srd52:class/wizard names \"srd52:spell/fire-bolt\", which the rules do not play yet"))

        // When
        val actual = toldOf(finding)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the adventure names that does not play is told under the adventure`() {
        // Given
        val finding = Assembled.Finding.NotPlayed(id("srd52:monster/ghoul"), null)
        val expected = listOf(Issue("a", null, "the adventure names \"srd52:monster/ghoul\", which the rules do not play yet"))

        // When
        val actual = toldOf(finding)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a build the rules refuse is told under the pregen's plugin`() {
        // Given
        val finding = Assembled.Finding.BuildRefused(id("srd52:pregen/x"), CharacterBuild.Finding.IncreaseOutsideBackground(Ability.Wisdom))
        val expected = listOf(Issue("srd52", null, "srd52:pregen/x cannot be built: its background does not raise Wisdom"))

        // When
        val actual = toldOf(finding)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen whose background's increase adds up to more than 3 is told what it adds`() {
        // Given
        val finding = Assembled.Finding.BuildRefused(id("srd52:pregen/x"), CharacterBuild.Finding.IncreaseBeyondBackground(4))
        val expected = listOf(
            Issue("srd52", null, "srd52:pregen/x cannot be built: its background's increase adds 4, more than +2 and +1 or +1 to three"),
        )

        // When
        val actual = toldOf(finding)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with no pregen and nothing to make a hero from is told under the adventure`() {
        // Given
        val finding = Assembled.Finding.OfTheRules(Rulebook.Finding.NoPregen)
        val expected = listOf(Issue("a", null, "there is no pregen to choose and nothing to make a hero from"))

        // When
        val actual = toldOf(finding)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight for those set apart with no defeat is told under the adventure, by the encounter and what it needs`() {
        // Given
        val finding = Assembled.Finding.ApartWithoutDefeat(Encounter.Id("vault"))
        val expected = listOf(Issue("a", null, "vault is a fight for those set apart and needs what happens if they lose (onDefeat)"))

        // When
        val actual = toldOf(finding)

        // Then
        assertEquals(expected, actual)
    }
}
