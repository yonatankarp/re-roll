package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Picking the condition a goblin at the roadside is given after failing its save against Blindness/Deafness: each
// condition by its name.

class ConditionChoicesTest {
    private val choosing = ChooseCondition(ActorId.PLAYER, spellId("blindness-deafness"), ROADSIDE_GOBLIN_1, listOf(Condition.Blinded, Condition.Deafened))

    private val asked = Pending.OfSystem(
        Decision<DndFrame, DndResume>("dnd5.5e:option:${ROADSIDE_GOBLIN_1.value}", ActorId.PLAYER, "Which?", choosing.options, choosing),
    )

    @Test
    fun `each condition is offered by its name`() {
        // Given
        val expected = listOf("Blinded" to "Blinded", "Deafened" to "Deafened")

        // When
        val actual = THE_VIEW.choices(asked, THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }
}
