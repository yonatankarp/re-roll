package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.spellcasting.BANE
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell's small print, worked out for its caster at the roadside: its numbers at the spell's own level, what each
// higher slot adds, and the spell's own text. Dara Wynn and Corin Vale at their first and fifth levels.

private val DARA = TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(10))

/** Bane as a spell of [level] adding [more] targets for each slot level above it, as other save spells print. */
private fun baneAsIf(level: Int, more: Int): Spell {
    val save = BANE.resolves as Spell.Resolution.Save
    val resolves = Spell.Resolution.Save(save.ability, save.onFail, moreTargets = more, targets = save.targets)
    return Spell(BANE.id, Spell.Level.of(level), BANE.range, resolves, concentration = BANE.concentration, seen = BANE.seen)
}

private fun castAtTheGoblin(spell: String, slot: Int? = null) =
    TurnChoice.Use(KnownAction.Id.Cast(spellId(spell)), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN, slot?.let(Spell.Level::of))

class SpellSmallPrintTest {
    @Test
    fun `a save cantrip at the fifth level gives the higher dc and the dice of its next tier`() {
        // Given
        val choice = TurnChoice.Cast(spellId("sacred-flame"), TurnChoice.Cast.Aim.At(ROADSIDE_GOBLIN_2, UNHURT_GOBLIN))
        val expected = "DC 14 DEX save, 2d8 radiant damage on a failure.\n\n${textOf("srd52:spell/sacred-flame")}"

        // When
        val actual = smallPrintOf(choice, daraAtTheRoadside(level = 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack cantrip at the fifth level hits harder with the dice of its next tier`() {
        // Given
        val expected = "+6 to hit, 2d10 fire damage on a hit.\n\n${textOf("srd52:spell/fire-bolt")}"

        // When
        val actual = smallPrintOf(castAtTheGoblin("fire-bolt"), corinAtTheRoadside(level = 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a levelled spell attack says what each slot above its own level adds`() {
        // Given
        val expected = "+6 to hit, 4d4 acid damage on a hit.\n\nEach slot level above 2 adds 1d4 damage.\n\n" +
            textOf("srd52:spell/acid-arrow")

        // When
        val actual = smallPrintOf(castAtTheGoblin("acid-arrow"), corinAtTheRoadside(level = 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack cast with a higher slot shows the numbers of the spells own level`() {
        // Given
        val expected = "+5 to hit, 4d6 radiant damage on a hit.\n\nEach slot level above 1 adds 1d6 damage.\n\n" +
            textOf("srd52:spell/guiding-bolt")

        // When
        val actual = smallPrintOf(castAtTheGoblin("guiding-bolt", slot = 2), daraAtTheRoadside(level = 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that afflicts on a failed save gives only its dc`() {
        // Given
        val choice = TurnChoice.Cast(spellId("sleep"), TurnChoice.Cast.Aim.Area)
        val expected = "DC 13 WIS save.\n\n${textOf("srd52:spell/sleep")}"

        // When
        val actual = smallPrintOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bane, a save spell, says each slot above its own level adds a target`() {
        // Given
        val choice = TurnChoice.Cast(spellId("bane"), TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))
        val state = daraAtTheRoadside().withBuild(clericPregen(1, levelled = listOf(BLESS, BANE)).built())
        val expected = "DC 13 CHA save.\n\nEach slot level above 1 adds 1 target.\n\n${textOf("srd52:spell/bane")}"

        // When
        val actual = smallPrintOf(choice, state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile deals its darts damage with no roll and adds a target for each higher slot`() {
        // Given
        val choice = TurnChoice.Cast(spellId("magic-missile"), TurnChoice.Cast.Aim.LowestHitPoints)
        val expected = "1d4+1 force damage, no roll.\n\nEach slot level above 1 adds 1 target.\n\n" +
            textOf("srd52:spell/magic-missile")

        // When
        val actual = smallPrintOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell with no roll and nothing more from a higher slot says so before its text`() {
        // Given
        val choice = TurnChoice.Cast(spellId("mage-armor"), TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(8)))
        val expected = "No roll needed.\n\n${textOf("srd52:spell/mage-armor")}"

        // When
        val actual = smallPrintOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a healing spell cast with a higher slot says each slot level above adds healing`() {
        // Given
        val choice = TurnChoice.Cast(spellId("healing-word"), DARA, Spell.Level.of(2))
        val expected = "No roll needed.\n\nEach slot level above 1 adds 2d4 healing.\n\n${textOf("srd52:spell/healing-word")}"

        // When
        val actual = smallPrintOf(choice, daraAtTheRoadside(level = 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aid whose higher slots the rules do not play says nothing of them`() {
        // Given
        val choice = TurnChoice.Cast(spellId("aid"), TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))
        val state = daraAtTheRoadside().withBuild(clericPregen(3, domain = LIFE_DOMAIN).built())
        val expected = "No roll needed.\n\n${textOf("srd52:spell/aid")}"

        // When
        val actual = smallPrintOf(choice, state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save spell of the second level says each slot above the second adds a target`() {
        // Given
        val choice = TurnChoice.Cast(spellId("bane"), TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))
        val state = daraAtTheRoadside().withBuild(clericPregen(3, levelled = listOf(BLESS, baneAsIf(level = 2, more = 1))).built())
        val expected = "DC 13 CHA save.\n\nEach slot level above 2 adds 1 target.\n\n${textOf("srd52:spell/bane")}"

        // When
        val actual = smallPrintOf(choice, state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save spell adding two targets a slot level says so in the plural`() {
        // Given
        val choice = TurnChoice.Cast(spellId("bane"), TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))
        val state = daraAtTheRoadside().withBuild(clericPregen(1, levelled = listOf(BLESS, baneAsIf(level = 1, more = 2))).built())
        val expected = "DC 13 CHA save.\n\nEach slot level above 1 adds 2 targets.\n\n${textOf("srd52:spell/bane")}"

        // When
        val actual = smallPrintOf(choice, state)

        // Then
        assertEquals(expected, actual)
    }
}
