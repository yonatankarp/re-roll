package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rules answer for a creature they play, read from what each option does rather than where it stands.

/** [resume] asked of the player, with the options it offers. */
private fun asking(resume: DndResume, options: List<Option>): Decision<DndFrame, DndResume> =
    Decision("dnd5.5e:test", ActorId.PLAYER, "What now?", options, resume)

class OfferedPolicyTest {
    @Test
    fun `the rules reroll a missed attack`() {
        // Given
        val missed = MissedAttack(ActorId.PLAYER, KnownAction.Id.UnarmedStrike, GOBLIN)
        val expected = Option.Id("reroll")

        // When
        val actual = THE_RULES.policy(asking(missed, missed.options), aNewRun(), noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules keep their place in the order rather than swap it`() {
        // Given
        val swap = InitiativeSwap(ActorId.PLAYER, listOf(ALLY))
        val expected = Option.Id("decline")

        // When
        val actual = THE_RULES.policy(asking(swap, swap.options), aNewRun(), noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules give the first command the spell offers`() {
        // Given
        val commanding = ChooseCommand(ActorId.PLAYER, COMMAND.id, GOBLIN, listOf(GROVEL, HALT))
        val expected = Option.Id("Grovel")

        // When
        val actual = THE_RULES.policy(asking(commanding, commanding.options), aNewRun(), noDice())

        // Then
        assertEquals(expected, actual)
    }
}
