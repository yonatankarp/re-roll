package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.anEffect
import com.yonatankarp.reroll.dnd.view.withHollis
import kotlin.test.Test
import kotlin.test.assertEquals

// What the hero's sheet calls an effect on him by where it came from.

class EffectSourceTagsTest {
    @Test
    fun `help a friend gave the hero is tagged by the tactic's word`() {
        // Given
        val helped = HOLLIS_CHOSEN.withHollis(effects = listOf(anEffect("tactic:help", ActiveEffect.What.Changes(Modifier.AdvantageOnChecks))))
        val expected = listOf("Help")

        // When
        val actual = THE_VIEW.party(helped).first().tags

        // Then
        assertEquals(expected, actual)
    }
}
