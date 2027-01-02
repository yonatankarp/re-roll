package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The deeds that end an effect on the one who has it, done on less trodden paths: an attack roll at an object on the
// map, a spell cast free of a slot, and a stat block's spell attack, which is its spell's casting.

// Invisible on the player until the deeds [endedBy] end it.
private fun invisibleUntil(vararg endedBy: Deed) = ActiveEffect(
    ActiveEffect.Source.of("test:veil"), ActorId.PLAYER, ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.Lasts.UntilEnded,
    endedBy = endedBy.toSet(),
)

class EndedByDeedsTest {
    @Test
    fun `an attack roll at a crate ends what an attack roll ends on the attacker`() {
        // Given
        val veiled = invisibleUntil(Deed.AttackRoll)
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(), 10)), thePlayer(SRD_FIGHTER).copy(effects = listOf(veiled)) to Square(5, 5),
            aGoblin() to Square(20, 20),
        )
        val expected = true

        // When
        val events = TACTIC_RULES.runFrame(
            DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE)), fight, ScriptedDice(listOf(2, 1, 5)),
        ).events.mapNotNull { (it as? Occurrence.Own)?.event }
        val actual = DndEvent.EffectRanOut(ActorId.PLAYER, veiled) in events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast free of a slot ends what a spell cast ends on the caster`() {
        // Given
        val veiled = invisibleUntil(Deed.SpellCast)
        val fight = theFavoredRangerBesideTheGoblins(ranger = aFavoredRanger().copy(effects = listOf(veiled)))
        val free = TurnChoice.Cast(HUNTERS_MARK.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10)), free = true)
        val expected = true

        // When
        val events = fight.played(DndFrame.TakeAction(ActorId.PLAYER, free), rules = FAVORED_RANGER_RULES).events
            .mapNotNull { (it as? Occurrence.Own)?.event }
        val actual = DndEvent.EffectRanOut(ActorId.PLAYER, veiled) in events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's spell attack ends what a spell cast ends on its monster, and its weapon attack does not`() {
        // Given: a monster rending at place 0 and casting Ice Knife at place 2, each attack missing on a 2
        val veiled = invisibleUntil(Deed.SpellCast)
        val monster = ActorId("m")
        val fight = anArena(
            aGoblin(monster, effects = listOf(veiled), hp = 200, statBlock = RENDS_OR_ICE_KNIFE) to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(5, 5),
        )
        val expected = mapOf(0 to false, 2 to true)

        // When
        val actual = expected.mapValues { (place, _) ->
            val attack = DndFrame.AttackRoll(monster, KnownAction.Id.Printed(place), ActorId.PLAYER)
            Occurrence.Own(DndEvent.EffectRanOut(monster, veiled)) in ARENA_RULES.runFrame(attack, fight, ScriptedDice(listOf(2, 2))).events
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's spell attack ends what an attack roll ends on its monster too`() {
        // Given: a monster casting Ice Knife at place 2, missing on a 2
        val veiled = invisibleUntil(Deed.AttackRoll)
        val monster = ActorId("m")
        val fight = anArena(
            aGoblin(monster, effects = listOf(veiled), hp = 200, statBlock = RENDS_OR_ICE_KNIFE) to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(5, 5),
        )
        val expected = true

        // When
        val attack = DndFrame.AttackRoll(monster, KnownAction.Id.Printed(2), ActorId.PLAYER)
        val actual = Occurrence.Own(DndEvent.EffectRanOut(monster, veiled)) in ARENA_RULES.runFrame(attack, fight, ScriptedDice(listOf(2, 2))).events

        // Then
        assertEquals(expected, actual)
    }
}
