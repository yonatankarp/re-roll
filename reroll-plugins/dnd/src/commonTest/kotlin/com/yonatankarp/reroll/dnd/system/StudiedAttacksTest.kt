package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenMastering
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.effectsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Studied Attacks: an attack roll that misses a creature gives the fighter Advantage on its next one against that
// creature, until the end of the fighter's next turn. The fighter on 5,5 and a goblin warrior (Armor Class 15) on 5,4.

private val PLAYER = ActorId.PLAYER

private val STUDIED = ActiveEffect(
    ActiveEffect.Source.of("feature:srd52:feature/studied-attacks"), PLAYER,
    ActiveEffect.What.Changes(Modifier.Vexed), ActiveEffect.Lasts.UntilCastersNextTurnEnds,
)

private val THE_MISS = DndFrame.MasteryMiss(PLAYER, LONGSWORD, GOBLIN)

private fun theStudiousFighterBeside(goblin: Actor = aGoblin(), build: CharacterBuild = aFighterKnowing(STUDIED_ATTACKS)): DndState =
    anArena(thePlayer(SRD_FIGHTER).copy(build = build) to Square(5, 5), goblin to Square(5, 4))

/** A human with Studied Attacks besides its own traits. */
private val A_STUDIOUS_HUMAN = Species(HUMAN.id, 30, HUMAN.traits + STUDIED_ATTACKS, HUMAN.choices)

class StudiedAttacksTest {
    @Test
    fun `a miss with a weapon is followed by what it teaches`() {
        // Given: a 2 on the d20 misses
        val expected = listOf(Next.Run(THE_MISS))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), theStudiousFighterBeside(), ScriptedDice(listOf(2))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss with a spell's attack is followed by what it teaches`() {
        // Given: a 2 on the d20 misses
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, species = A_STUDIOUS_HUMAN).built())
        val fight = anArena(wizard to Square(5, 5), aGoblin() to Square(5, 1))
        val expected = listOf(Next.Run(DndFrame.MasteryMiss(PLAYER, CAST_FIRE_BOLT, GOBLIN)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GOBLIN), fight, ScriptedDice(listOf(2))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin missed is open to the fighter until the end of its next turn`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, STUDIED))) to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = theStudiousFighterBeside().running(THE_MISS, rules = ARENA_RULES).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the next attack at the goblin studied rolls two d20s and spends what the miss taught`() {
        // Given: 3 and 9 on the two d20s, and the 9 misses too
        val studied = theStudiousFighterBeside(aGoblin(effects = listOf(STUDIED)))
        val expected = listOf(3, 9) to true

        // When
        val attacked = attacked(studied, PLAYER, LONGSWORD, GOBLIN, 3, 9)
        val actual = attacked.rolls to (Occurrence.Own(DndEvent.EffectEnded(GOBLIN, STUDIED.source, PLAYER)) in attacked.events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter without the feature learns nothing from a miss`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theStudiousFighterBeside(build = aFighterKnowing()).running(THE_MISS, rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin down is not studied`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theStudiousFighterBeside(aGoblin(hp = 0)).running(THE_MISS, rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the same miss drops with its graze is not studied`() {
        // Given: 2 Hit Points left, and the greatsword grazes for 3
        val studious = fighterPregenMastering("greatsword", species = A_STUDIOUS_HUMAN).built()
        val fight = anArena(theFighterMastering("greatsword").copy(build = studious) to Square(5, 5), aGoblin(hp = 2) to Square(5, 4))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.after(fight.masteryOfTheMiss(swinging("greatsword")).first).effectsOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }
}
