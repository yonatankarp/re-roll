package com.yonatankarp.reroll.dnd.view.card

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// An award of points that crosses two levels, played as the engine plays it: the cleric pregen and a companion
// fighter given 900 points, each pick the player is asked answered with its first option, and the card the session
// shows at each pick and after the last read as it would read it (the decision's card, else the moment).

/** Dice that always come up their lowest, for the companion's picks by policy. */
private val THE_LOWEST = object : Dice {
    override fun below(count: Int): Int = 0
}

/** The card shown at each decision the award asks, then the one shown once it has played out. */
private val SHOWN: List<Card?> by lazy {
    var state = DndState(listOf(aRunAs(SRD_CLERIC).player, fighter(ALLY)))
    val shown = mutableListOf<Card?>()
    var said = mutableListOf<Telling.Said<DndState, DndEvent>>()
    val told = { events: List<Occurrence<DndEvent>> ->
        events.forEach { occurrence -> said += Telling.Said(occurrence, state).also { state = state.after(listOf(occurrence)) } }
    }
    val first = THE_RULES.applyEffect(DndEffect.AwardXp(900), state, THE_LOWEST)
    told(first.events)
    val stack = ArrayDeque<Next<DndFrame, DndResume>>(first.next.reversed())
    while (stack.isNotEmpty()) {
        when (val step = stack.removeLast()) {
            is Next.Run -> {
                val result = THE_RULES.runFrame(step.frame, state, THE_LOWEST)
                told(result.events)
                stack.addAll(result.next.reversed())
            }
            is Next.Ask -> {
                val pending = Pending.OfSystem<DndFrame, DndResume>(step.decision)
                shown += THE_VIEW.card(pending, state) ?: THE_VIEW.moment(said, pending, state)
                said = mutableListOf()
                stack.addLast(Next.Run(step.decision.answered(step.decision.options.first().id)))
            }
        }
    }
    shown + THE_VIEW.moment(said, state)
}

class AwardMomentsTest {
    @Test
    fun `an award crossing two levels is a fanfare once, however many picks it asks`() {
        // Given: the sting plays as a fanfare card comes on an answer
        val expected = 1

        // When
        val actual = (listOf<Card?>(null) + SHOWN).zipWithNext().count { (before, after) -> after?.fanfare == true && after != before }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the player picks for level 3, their level 2 is shown done above, and the companion's level 3 done after`() {
        // Given
        val choosing = SHOWN.first { card -> card?.members.orEmpty().any { it.step == Card.Member.Step.Choosing && it.heading.endsWith("level 3") } }
        val player = choosing!!.members.first { it.step == Card.Member.Step.Choosing }.name
        val expected = listOf(
            "$player reaches level 2" to Card.Member.Step.Done,
            "$player reaches level 3" to Card.Member.Step.Choosing,
        )

        // When
        val actual = choosing.members.filter { it.name == player }.map { it.heading to it.step }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion done while the player picks for level 3 is the level 3 it took in this award`() {
        // Given
        val choosing = SHOWN.first { card -> card?.members.orEmpty().any { it.step == Card.Member.Step.Choosing && it.heading.endsWith("level 3") } }
        val player = choosing!!.members.first { it.step == Card.Member.Step.Choosing }.name
        val expected = listOf("level 3" to Card.Member.Step.Done)

        // When
        val actual = choosing.members.filter { it.name != player }.map { it.heading.substringAfterLast("reaches ") to it.step }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every level the award gave the player is shown on a card, level 2 then level 3`() {
        // Given
        val expected = listOf("level 2", "level 3")

        // When
        val actual = SHOWN.filterNotNull().flatMap { card -> card.members.filter { it.step != Card.Member.Step.Choosing } }
            .filter { it.name == SHOWN.firstNotNullOf { card -> card?.members?.firstOrNull { it.step == Card.Member.Step.Choosing }?.name } }
            .map { it.heading.substringAfterLast("reaches ") }.distinct()

        // Then
        assertEquals(expected, actual)
    }
}
