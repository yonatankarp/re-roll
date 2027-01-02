package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Tireless: a level of Exhaustion gone as its bearer finishes a Short Rest. The ranger, of 12 Hit Points, rests alone.

private val PLAYER = ActorId.PLAYER

private val A_LEVEL_LESS: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ExhaustionChanged(PLAYER, -1))

private fun theRun(exhaustion: Int, ranger: Actor = aRanger().knowing(TIRELESS)): DndState =
    aRunAs(SRD_FIGHTER).withPlayer { it.copy(build = ranger.build, hp = 12, exhaustion = Actor.Exhaustion.of(exhaustion)) }

private fun DndState.finishing(rest: Rest): List<Occurrence<DndEvent>> =
    running(DndFrame.FinishRest(rest, restStart())).events

/** The changes of Exhaustion among [this]. */
private fun List<Occurrence<DndEvent>>.ofExhaustion() = filter { (it as? Occurrence.Own)?.event is DndEvent.ExhaustionChanged }

class TirelessTest {
    @Test
    fun `a tireless ranger finishing a short rest loses a level of exhaustion before the hour passes`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.Rested(PLAYER, Rest.Short, 12, Actor.Spent.Nothing, 0, 0)), A_LEVEL_LESS,
            Occurrence.Own(DndEvent.RestFinished(Rest.Short, 1)),
        )

        // When
        val actual = theRun(exhaustion = 2).finishing(Rest.Short)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tireless ranger with no exhaustion loses none`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theRun(exhaustion = 0).finishing(Rest.Short).ofExhaustion()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest eases its exhaustion no further than it does anyone's`() {
        // Given
        val expected = 1

        // When
        val weary = theRun(exhaustion = 2)
        val actual = weary.finishing(Rest.Long).fold(weary) { state, event -> state.afterOwn(listOf(event)) }
            .actors.getValue(PLAYER).exhaustion.levels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranger that is not tireless keeps its exhaustion over a short rest`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theRun(exhaustion = 2, ranger = aRanger()).finishing(Rest.Short).ofExhaustion()

        // Then
        assertEquals(expected, actual)
    }
}
