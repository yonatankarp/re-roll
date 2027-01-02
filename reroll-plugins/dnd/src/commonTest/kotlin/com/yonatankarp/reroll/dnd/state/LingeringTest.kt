package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Effects that outlast a fight: one a foe left lingers past it, and the time that passes after runs it down.

private val PLAYER = ActorId.PLAYER
private val GOBLIN = ActorId("goblin")

/** A Blinded left by [caster], lingering for [hours] after its fight, or ending with it when null. */
private fun blindedBy(caster: ActorId, hours: Int?) =
    conditionFrom(Condition.Blinded, caster = caster).copy(lingers = hours?.let(ActiveEffect.Lingers::Hours))

private fun DndState.lingering(): List<Int?> =
    actors.getValue(PLAYER).effects.map { (it.lingers as? ActiveEffect.Lingers.Hours)?.hours }

private fun aPartyUnder(vararg effects: ActiveEffect) = DndState(listOf(fighter(PLAYER, effects = effects.toList())))

class LingeringTest {
    @Test
    fun `as a fight ends only a foe's lingering effect stays, not a friend's, one whose caster is gone or one that does not linger`() {
        // Given
        val fight = aFight(
            fighter(
                PLAYER,
                effects = listOf(blindedBy(GOBLIN, 3), blindedBy(ALLY, 2), blindedBy(GOBLIN, null), blindedBy(ActorId("gone"), 4)),
            ),
            fighter(ALLY),
            goblin(GOBLIN),
        )
        val expected = listOf(blindedBy(GOBLIN, 3))

        // When
        val actual = fight.after(DndEvent.CombatEnded).actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest's hour runs a lingering effect down and ends one with an hour left`() {
        // Given
        val party = aPartyUnder(blindedBy(GOBLIN, 3), blindedBy(GOBLIN, 1))
        val expected = listOf<Int?>(2)

        // When
        val actual = party.after(DndEvent.RestFinished(Rest.Short, Rest.Short.hours)).lingering()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest's eight hours end an effect lingering for eight and leave one lingering for nine an hour`() {
        // Given
        val party = aPartyUnder(blindedBy(GOBLIN, 9), blindedBy(GOBLIN, 8))
        val expected = listOf<Int?>(1)

        // When
        val actual = party.after(DndEvent.RestFinished(Rest.Long, Rest.Long.hours)).lingering()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what lasts until a long rest outlasts its fight, hours and short rests, and ends for the one who finishes a long rest`() {
        // Given
        val drained = conditionFrom(Condition.Blinded, caster = ALLY).copy(lingers = ActiveEffect.Lingers.UntilALongRest)
        val fight = aFight(fighter(PLAYER, effects = listOf(drained)), goblin(GOBLIN)).after(DndEvent.CombatEnded)
        val rests = listOf(Rest.Short, Rest.Long).map { rest ->
            listOf(DndEvent.Rested(PLAYER, rest, 12, Actor.Spent.Nothing, 0, 0), DndEvent.RestFinished(rest, rest.hours))
        }
        val unrested = listOf(DndEvent.RestFinished(Rest.Long, Rest.Long.hours))
        val expected = listOf(listOf(drained), listOf(drained), listOf(drained), listOf(drained), emptyList())

        // When
        val actual = (listOf(emptyList(), listOf(DndEvent.TimePassed(24)), unrested) + rests)
            .map { events -> fight.after(*events.toTypedArray()).actors.getValue(PLAYER).effects }

        // Then
        assertEquals(expected, actual)
    }
}
