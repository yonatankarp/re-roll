package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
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

// Picking the ability Hex hinders on a goblin at the roadside: each by its name.

class HindranceChoicesTest {
    @Test
    fun `each ability is offered by its name`() {
        // Given
        val choosing = ChooseHindrance(ActorId.PLAYER, ActiveEffect.Source.of("spell:srd52:spell/hex"), ROADSIDE_GOBLIN_1, Ability.entries)
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:option:${ROADSIDE_GOBLIN_1.value}", ActorId.PLAYER, "Which?", choosing.options, choosing)
        val expected = listOf(
            "Strength" to "Strength", "Dexterity" to "Dexterity", "Constitution" to "Constitution",
            "Intelligence" to "Intelligence", "Wisdom" to "Wisdom", "Charisma" to "Charisma",
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }
}
