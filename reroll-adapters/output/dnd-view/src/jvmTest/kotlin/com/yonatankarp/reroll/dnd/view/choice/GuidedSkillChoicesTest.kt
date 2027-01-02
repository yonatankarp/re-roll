package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Picking the skill Guidance guides the hero in: each by its name.

class GuidedSkillChoicesTest {
    @Test
    fun `each skill is offered by its name`() {
        // Given
        val choosing = ChooseGuidedSkill(
            ActorId.PLAYER, spellId("guidance"), ActorId.PLAYER, listOf(Skill.Stealth, Skill.SleightOfHand, Skill.AnimalHandling),
        )
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:option:player", ActorId.PLAYER, "Which?", choosing.options, choosing)
        val expected = listOf("Stealth" to "Stealth", "SleightOfHand" to "Sleight of Hand", "AnimalHandling" to "Animal Handling")

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), HOLLIS_CHOSEN).labels()

        // Then
        assertEquals(expected, actual)
    }
}
