package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's spell attack, as Ice Knife its Spellcasting casts, plays as its other attacks do, at its printed bonus,
// range and damage. It casts a spell, so a creature barred from spells (as Befuddlement bars it) is offered none and
// drops one from a Multiattack routine without making it up, and none is made as an Opportunity Attack or by its
// Rampage. A Multiattack repeats a spell attack only where its sentence says so. The monster on 5,4, its turn, 200 Hit
// Points, the fighter (Armor Class 19) on 5,5, unless the test says otherwise.

private val PLAYER = ActorId.PLAYER
private val MONSTER = ActorId("m")

private val BARRED = ActiveEffect(
    ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded,
)

/** [statBlock] on 5,4, barred from spells where [barred] says, its turn, with the fighter at [player]. */
private fun aFight(statBlock: ContentId, barred: Boolean = false, player: Square = Square(5, 5)): DndState = anArena(
    aGoblin(MONSTER, effects = listOfNotNull(BARRED.takeIf { barred }), hp = 200, statBlock = statBlock) to Square(5, 4),
    thePlayer(SRD_FIGHTER) to player,
)

private fun DndState.attacksOffered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

/** The attack rolls the monster's choice of its action at [place] at the player queues. */
private fun DndState.choosing(place: Int): List<KnownAction.Id> {
    val choice = TurnChoice.Use(KnownAction.Id.Printed(place), PLAYER, TurnChoice.Use.Looks.HitPoints(12))
    return ARENA_RULES.runFrame(DndFrame.TakeAction(MONSTER, choice), this, noDice()).next
        .mapNotNull { ((it as? Next.Run)?.frame as? DndFrame.AttackRoll)?.action }
}

private fun printed(vararg places: Int) = places.map { KnownAction.Id.Printed(it) }

class MonsterSpellAttackTest {
    @Test
    fun `a monster is offered its spell attack beside its other attacks`() {
        // Given
        val expected = listOf("monster:0|player", "monster:2|player")

        // When
        val actual = aFight(RENDS_OR_ICE_KNIFE).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster barred from spells is offered no spell attack`() {
        // Given
        val expected = listOf("monster:0|player")

        // When
        val actual = aFight(RENDS_OR_ICE_KNIFE, barred = true).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ice knife in place of one rend makes two rends and ice knife`() {
        // Given
        val expected = printed(0, 0, 2)

        // When
        val actual = aFight(RENDS_OR_ICE_KNIFE).choosing(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a routine naming ice knife beside two rends makes all three`() {
        // Given
        val expected = printed(0, 0, 1)

        // When
        val actual = aFight(RENDS_AND_ICE_KNIFE).choosing(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster barred from spells drops ice knife from its routine and makes no third rend`() {
        // Given
        val expected = printed(0, 0)

        // When
        val actual = aFight(RENDS_AND_ICE_KNIFE, barred = true).choosing(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack of a multiattack printing no sentence is made once`() {
        // Given
        val expected = printed(0)

        // When
        val actual = aFight(LONE_ICE_KNIFE).choosing(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack the multiattack doesn't name is made once`() {
        // Given
        val expected = printed(1)

        // When
        val actual = aFight(CLAWS_AND_RAY).choosing(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ice knife that hits deals its 1d10 piercing and nothing else`() {
        // Given: the fighter 30 feet off, so the ranged attack has no Disadvantage; a 15 hits at 26, a 7 on the d10
        val fight = aFight(LONE_ICE_KNIFE, player = Square(5, 10))
        val choice = TurnChoice.Use(KnownAction.Id.Printed(0), PLAYER, TurnChoice.Use.Looks.HitPoints(12))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(MONSTER, Actor.Budget.Part.Action)),
            reported(MONSTER, KnownAction.Id.Printed(0), 15, 26, PLAYER, 19, A_HIT),
            Occurrence.Own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Piercing)),
        )

        // When
        val actual = fight.played(DndFrame.TakeAction(MONSTER, choice), 15, 7).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster makes no opportunity attack with a melee spell attack but with the claw after it`() {
        // Given
        val fight = aFight(SHOCK_THEN_CLAW).atTurnOf(PLAYER)
        val expected = DndFrame.AttackRoll(MONSTER, KnownAction.Id.Printed(1), PLAYER, opportunity = true, provokedFrom = Square(5, 5))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.Move(PLAYER, Square(5, 6)), fight, noDice()).next
            .firstNotNullOf { (it as? Next.Run)?.frame as? DndFrame.AttackRoll }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster barred from spells threatens nothing with its spell attack alone`() {
        // Given
        val free = aFight(LONE_ICE_KNIFE)
        val barred = aFight(LONE_ICE_KNIFE, barred = true)
        val expected = true to 0.0

        // When
        val actual = (free.threat(free.actors.getValue(MONSTER), ARENA_RULEBOOK) > 0.0) to barred.threat(barred.actors.getValue(MONSTER), ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shock that damages a bloodied ally sets off the rampage that makes it again`() {
        // Given
        val expected = listOf(DndEvent.BudgetSpent(MONSTER, Actor.Budget.Part.BonusAction), DndEvent.ResourceSpent(MONSTER, Actor.Resource.of(SHOCK_RAMPAGES.name), 1))

        // When
        val actual = shockHittingABloodiedAlly(barred = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster barred from spells makes no rampage with a spell attack`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = shockHittingABloodiedAlly(barred = true)

        // Then
        assertEquals(expected, actual)
    }
}

/** What the rampaging Shock's hit on an ally of 6 Hit Points beside it adds besides the damage, its d8 showing 1. */
private fun shockHittingABloodiedAlly(barred: Boolean): List<DndEvent> {
    val fight = anArena(
        aGoblin(MONSTER, effects = listOfNotNull(BARRED.takeIf { barred }), hp = 200, statBlock = RAMPAGING_SHOCK) to Square(5, 4),
        anAlly(hp = 6) to Square(5, 5),
    )
    val result = ARENA_RULES.runFrame(DndFrame.ApplyHit(MONSTER, KnownAction.Id.Printed(0), ALLY, false, Edge.None), fight, ScriptedDice(listOf(1)))
    return result.events.mapNotNull { (it as? Occurrence.Own)?.event }.filter { it !is DndEvent.Damaged }
}
