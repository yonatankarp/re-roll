package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// The player asked at the roadside whether to spend a Luck Point: before a Constitution save to keep Concentration, its
// own attack roll at the first goblin, or that goblin's attack roll at it.

private fun asked(offer: LuckOffer, prompt: String) =
    Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:luck:player:${offer.test.name.lowercase()}", ActorId.PLAYER, prompt, offer.options, offer))

class LuckChoicesTest {
    @Test
    fun `a luck point is spent or the roll made as it is, in one plain list`() {
        // Given
        val offer = LuckOffer(ActorId.PLAYER, Passive.Lucky.Test.Save, DndFrame.ConcentrationSave(ActorId.PLAYER, Dc.of(10)), 3)
        val asked = Pending.OfSystem(
            Decision<DndFrame, DndResume>(
                "dnd5.5e:luck:player:save", ActorId.PLAYER, "Spend a Luck Point for Advantage on this saving throw? 3 left.", offer.options, offer,
            ),
        )
        val expected = listOf("luck" to "Spend a Luck Point", "decline" to "Roll as it is")

        // When
        val actual = THE_VIEW.choices(asked, THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a luck point on its own attack roll is spent or the roll made as it is`() {
        // Given
        val offer = LuckOffer(ActorId.PLAYER, Passive.Lucky.Test.Attack, DndFrame.AttackRoll(ActorId.PLAYER, KnownAction.Id.Printed(0), ROADSIDE_GOBLIN_1), 3)
        val expected = listOf("luck" to "Spend a Luck Point", "decline" to "Roll as it is")

        // When
        val actual = THE_VIEW.choices(asked(offer, "Spend a Luck Point for Advantage on this attack roll? 3 left."), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a luck point on a goblin's attack roll names the goblin given disadvantage`() {
        // Given
        val offer = LuckOffer(ActorId.PLAYER, Passive.Lucky.Test.Attacked, DndFrame.AttackRoll(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(0), ActorId.PLAYER), 2)
        val expected = listOf("luck" to "Spend a Luck Point: Goblin Warrior 1 rolls with Disadvantage", "decline" to "Let it roll")

        // When
        val actual = THE_VIEW.choices(
            asked(offer, "A foe makes an attack roll against you. Spend a Luck Point to give it Disadvantage? 2 left."), THE_ROADSIDE,
        ).labels()

        // Then
        assertEquals(expected, actual)
    }
}
