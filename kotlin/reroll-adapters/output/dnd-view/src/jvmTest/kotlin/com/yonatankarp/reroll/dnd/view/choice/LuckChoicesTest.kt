package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// The player asked at the roadside, before a Constitution save to keep Concentration, whether to spend a Luck Point.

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
}
