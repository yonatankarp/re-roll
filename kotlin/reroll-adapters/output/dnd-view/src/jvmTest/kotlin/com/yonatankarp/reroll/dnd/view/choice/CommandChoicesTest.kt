package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Commanded
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.ChooseCommand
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

// Picking the command a goblin at the roadside follows after failing its save against Command: each by what it has
// the goblin do, named.

class CommandChoicesTest {
    @Test
    fun `each command says what the goblin will do`() {
        // Given
        val choosing = ChooseCommand(
            ActorId.PLAYER, spellId("command"), ROADSIDE_GOBLIN_1, listOf(Commanded.Command.Halt, Commanded.Command.Grovel),
        )
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:option:${ROADSIDE_GOBLIN_1.value}", ActorId.PLAYER, "Which?", choosing.options, choosing)
        val expected = listOf(
            "Halt" to "Halt: Goblin Warrior 1 neither moves nor acts",
            "Grovel" to "Grovel: Goblin Warrior 1 falls prone and does nothing more",
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }
}
