package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.INFERNAL_LEGACY
import com.yonatankarp.reroll.dnd.character.SORCERER
import com.yonatankarp.reroll.dnd.character.TAKING_AGONIZING_BLAST
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_SPEAR
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.lineage
import com.yonatankarp.reroll.dnd.character.spellAbility
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Agonizing Blast and Eldritch Spear ride only a Warlock cantrip, one learned at the warlock's own levels: never the
// Fire Bolt of a tiefling's infernal legacy, nor one learned at a sorcerer level. Each warlock is at Warlock level 2,
// Charisma 17 (+3), with both riders, and knows no Warlock cantrip that attacks, so Fire Bolt's hit deals its d10 alone
// and it reaches its own 120 feet, not 180. It stands on 5,5 of open ground 60 by 60.

private val RIDERS = level(WARLOCK, CharacterBuild.Answer.Invocation(TAKING_AGONIZING_BLAST), CharacterBuild.Answer.Invocation(TAKING_ELDRITCH_SPEAR))

/** A tiefling warlock of the infernal legacy, knowing no Warlock cantrip. */
private fun theTieflingWarlock() = aWarlock(
    aWarlockBuild(
        level = 2, cantrips = emptyList(), riding = true, species = TIEFLING,
        origin = listOf(lineage(INFERNAL_LEGACY), spellAbility(Ability.Charisma)),
    ),
)

/** A sorcerer that learned Fire Bolt at its sorcerer level, then went on as a warlock knowing no Warlock cantrip. */
private fun theSorcererWarlock() = aWarlock(
    buildOf(
        abilityScores(8, 13, 15, 10, 12, 15), ACOLYTE, mapOf(Ability.Charisma to 2, Ability.Wisdom to 1),
        listOf(level(SORCERER, spells(FIRE_BOLT)), level(WARLOCK), RIDERS),
    ).built(),
)

private fun DndState.hitWithFireBolt(face: Int) =
    ARENA_RULES.runFrame(DndFrame.ApplyHit(ALLY, CAST_FIRE_BOLT, GOBLIN, critical = false, edge = Edge.None, slot = null), this, ScriptedDice(listOf(face))).events

private fun Actor.offersFireBoltAt(feet: Int): Boolean {
    val fight = theCompanionAmong(this, aGoblin() to Square(5, 5 + feet / 5), terrain = openGround(60, 60))
    return requireNotNull(ARENA_RULES.nextDecision(fight)).options.any { it.id == Option.Id("${CAST_FIRE_BOLT.key}|goblin") }
}

class CantripRiderClassTest {
    @Test
    fun `a tiefling warlock's fire bolt from its legacy rides nothing, its hit dealing its d10 alone`() {
        // Given
        val fight = anArena(theTieflingWarlock() to Square(5, 5), aGoblin(hp = 20) to Square(5, 0))
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 7, false, false, DamageType.Fire)))

        // When
        val actual = fight.hitWithFireBolt(7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `eldritch spear never lengthens the tiefling's fire bolt past its 120 feet`() {
        // Given
        val expected = false

        // When
        val actual = theTieflingWarlock().offersFireBoltAt(125)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tiefling's fire bolt still reaches a goblin within its own 120 feet`() {
        // Given
        val expected = true

        // When
        val actual = theTieflingWarlock().offersFireBoltAt(120)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fire bolt learned at a sorcerer level is no warlock cantrip, its hit dealing its d10 alone`() {
        // Given
        val fight = anArena(theSorcererWarlock() to Square(5, 5), aGoblin(hp = 20) to Square(5, 0))
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 7, false, false, DamageType.Fire)))

        // When
        val actual = fight.hitWithFireBolt(7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `eldritch spear never lengthens a fire bolt learned at a sorcerer level`() {
        // Given
        val expected = false

        // When
        val actual = theSorcererWarlock().offersFireBoltAt(125)

        // Then
        assertEquals(expected, actual)
    }
}
