package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Where an attack goes once its target is gone, at the roadside: each goblin worded as the attack is offered on a turn,
// by the attack and the goblin, with how hurt it looks.

private val LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))

class RetargetChoicesTest {
    @Test
    fun `each goblin the attack may go to is named after the longsword with how it looks`() {
        // Given
        val choosing = ChooseRetarget(ActorId.PLAYER, LONGSWORD, null, null, false, listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2))
        val asked = Pending.OfSystem(
            Decision<DndFrame, DndResume>("dnd5.5e:retarget:player", ActorId.PLAYER, "Where does the attack go now?", choosing.options, choosing),
        )
        val expected = listOf(
            ROADSIDE_GOBLIN_1.value to "Longsword: Goblin Warrior 1 (unhurt)",
            ROADSIDE_GOBLIN_2.value to "Longsword: Goblin Warrior 2 (unhurt)",
        )

        // When
        val actual = THE_VIEW.choices(asked, THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }
}
