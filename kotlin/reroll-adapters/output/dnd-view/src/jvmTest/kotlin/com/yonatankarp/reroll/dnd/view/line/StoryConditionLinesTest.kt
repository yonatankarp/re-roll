package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.dnd.system.GOBLIN_CHIEF
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.encounterOf
import com.yonatankarp.reroll.dnd.system.seeded
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What the player is told of a condition the story leaves Hollis Brand for the next fight: as it is left, as the
// roadside fight (two goblin warriors) starts and it takes hold, and as it is dropped there for want of its source.

private val FEAR_OF_THE_WARRIORS = PendingCondition(ActorId.PLAYER, Condition.Frightened, Monster.Id(GOBLIN_WARRIOR))
private val FEAR_OF_THE_CHIEF = PendingCondition(ActorId.PLAYER, Condition.Frightened, Monster.Id(GOBLIN_CHIEF))

/** Hollis's run with [pending] left for the next fight. */
private fun leftWith(pending: PendingCondition): DndState = HOLLIS_CHOSEN.after(listOf(Occurrence.Own(DndEvent.ConditionPending(pending))))

/** The lines told as [encounter] starts from [this] run, each against the run before it. */
private fun DndState.toldStarting(encounter: DndEncounter = ROADSIDE_FIGHT): List<String> {
    var state = this
    return THE_RULES.startEncounter(encounter, NO_WAY_OUT, this, seeded("start-0")).events.mapNotNull { occurrence ->
        THE_VIEW.line(occurrence, state).also { state = state.after(listOf(occurrence)) }
    }
}

class StoryConditionLinesTest {
    @Test
    fun `a fear left for the next fight is told with what it is of`() {
        // Given
        val expected = "Hollis Brand is frightened of the Goblin Warrior until the next fight."

        // When
        val actual = told(DndEvent.ConditionPending(FEAR_OF_THE_WARRIORS), HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition with no source left for the next fight is told plainly`() {
        // Given
        val expected = "Hollis Brand is poisoned until the next fight."

        // When
        val actual = told(DndEvent.ConditionPending(PendingCondition(ActorId.PLAYER, Condition.Poisoned)), HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fear taking hold as the fight starts is told once, of the warrior it is bound to`() {
        // Given
        val expected = listOf("A fight breaks out!", "Hollis Brand starts the fight frightened of Goblin Warrior 1.")

        // When
        val actual = leftWith(FEAR_OF_THE_WARRIORS).toldStarting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poison with no source taking hold names no one it is of`() {
        // Given
        val expected = listOf("A fight breaks out!", "Hollis Brand starts the fight poisoned.")

        // When
        val actual = leftWith(PendingCondition(ActorId.PLAYER, Condition.Poisoned)).toldStarting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear whose source is not in the fight is told as dropped`() {
        // Given
        val expected = listOf("A fight breaks out!", "Hollis Brand is no longer frightened, with no Goblin Chief in the fight.")

        // When
        val actual = leftWith(FEAR_OF_THE_CHIEF).toldStarting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight started with nothing left for it tells only that it breaks out`() {
        // Given
        val expected = listOf("A fight breaks out!")

        // When
        val actual = HOLLIS_CHOSEN.toldStarting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead hero's fear of a creature not in the fight is not told as dropped`() {
        // Given
        val expected = listOf("A fight breaks out!")

        // When
        val actual = HOLLIS_CHOSEN.withHollis(hp = 0, failures = 3).after(listOf(Occurrence.Own(DndEvent.ConditionPending(FEAR_OF_THE_CHIEF)))).toldStarting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two conditions dropped as one fight starts are each told`() {
        // Given
        val charmByTheChief = PendingCondition(ActorId.PLAYER, Condition.Charmed, Monster.Id(GOBLIN_CHIEF))
        val expected = listOf(
            "A fight breaks out!",
            "Hollis Brand is no longer frightened, with no Goblin Chief in the fight. " +
                "Hollis Brand is no longer charmed, with no Goblin Chief in the fight.",
        )

        // When
        val actual = leftWith(FEAR_OF_THE_CHIEF).after(listOf(Occurrence.Own(DndEvent.ConditionPending(charmByTheChief)))).toldStarting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear of a creature that arrives only later is told as dropped as the fight starts`() {
        // Given: the chief arrives in round 2
        val chiefLater = encounterOf(
            "roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2), DndEncounter.Fielded(GOBLIN_CHIEF, 1, arrives = Arrives.Round(2)),
        )
        val expected = listOf("A fight breaks out!", "Hollis Brand is no longer frightened, with no Goblin Chief in the fight.")

        // When
        val actual = leftWith(FEAR_OF_THE_CHIEF).toldStarting(chiefLater)

        // Then
        assertEquals(expected, actual)
    }
}
