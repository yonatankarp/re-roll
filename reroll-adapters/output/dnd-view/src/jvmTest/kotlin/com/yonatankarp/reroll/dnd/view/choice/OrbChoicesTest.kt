package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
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

// Chromatic Orb's two questions at the roadside: the type the orb is cast in, each by its name, and where it leaps,
// each goblin named with its Hit Points.

private val THE_ORB = KnownAction.Id.Cast(spellId("chromatic-orb"))

private fun asked(resume: DndResume, prompt: String) =
    Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:orb:player", ActorId.PLAYER, prompt, resume.optionsOf(), resume))

private fun DndResume.optionsOf() = when (this) {
    is ChooseOrbType -> options
    is ChooseLeap -> options
    else -> error("Not an orb's question: $this")
}

class OrbChoicesTest {
    @Test
    fun `each type the orb may be is named`() {
        // Given
        val choosing = ChooseOrbType(ActorId.PLAYER, THE_ORB, ROADSIDE_GOBLIN_1, Spell.Level.of(1), listOf(DamageType.Acid, DamageType.Fire))
        val expected = listOf("Acid" to "Acid", "Fire" to "Fire")

        // When
        val actual = THE_VIEW.choices(asked(choosing, "Which type of orb?"), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each goblin the orb may leap to is named with its hit points`() {
        // Given
        val choosing = ChooseLeap(ActorId.PLAYER, THE_ORB, Spell.Level.of(1), listOf(ROADSIDE_GOBLIN_1), DamageType.Acid, listOf(ROADSIDE_GOBLIN_2))
        val hp = THE_ROADSIDE.actors.getValue(ROADSIDE_GOBLIN_2).hp
        val expected = listOf(ROADSIDE_GOBLIN_2.value to "Leap to Goblin Warrior 2 ($hp HP)")

        // When
        val actual = THE_VIEW.choices(asked(choosing, "Where does the orb leap?"), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }
}
