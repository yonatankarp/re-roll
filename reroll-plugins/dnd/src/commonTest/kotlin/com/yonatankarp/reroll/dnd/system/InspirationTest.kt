package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private fun DndState.granted(): DndState =
    after(THE_RULES.applyEffect(DndEffect.GrantInspiration, this, noDice()).events)

private fun DndState.hasInspiration(): Boolean = THE_RULES.holds(DndPredicate.HasInspiration, this)

class InspirationTest {
    @Test
    fun `granting inspiration gives it to the player's character`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected = listOf(Occurrence.Own(DndEvent.InspirationGranted(ActorId.PLAYER)))

        // When
        val actual = THE_RULES.applyEffect(DndEffect.GrantInspiration, fighter, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `granting inspiration already held grants it again`() {
        // Given
        val inspired = aRunAs(SRD_FIGHTER).granted()
        val expected = listOf(Occurrence.Own(DndEvent.InspirationGranted(ActorId.PLAYER)))

        // When
        val actual = THE_RULES.applyEffect(DndEffect.GrantInspiration, inspired, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character just chosen has no inspiration`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)

        // When
        val actual = fighter.hasInspiration()

        // Then
        assertFalse(actual)
    }

    @Test
    fun `a character granted inspiration has it`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)

        // When
        val actual = fighter.granted().hasInspiration()

        // Then
        assertTrue(actual)
    }

    @Test
    fun `a character granted inspiration twice still has it, and is no different`() {
        // Given
        val expected = aRunAs(SRD_FIGHTER).withPlayer { it.copy(heroicInspiration = true) }

        // When
        val actual = aRunAs(SRD_FIGHTER).granted().granted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with no player has no inspiration`() {
        // Given
        val nobody = DndState(emptyList())

        // When
        val actual = nobody.hasInspiration()

        // Then
        assertFalse(actual)
    }

    @Test
    fun `inspiration granted before a character is chosen is kept once it is`() {
        // Given
        val inspiredFirst = aNewRun().granted()
        val frame = requireNotNull(THE_RULES.nextDecision(inspiredFirst)).answered(optionFor(SRD_WIZARD))

        // When
        val actual = inspiredFirst.after(THE_RULES.runFrame(frame, inspiredFirst, noDice()).events).hasInspiration()

        // Then
        assertTrue(actual)
    }
}
