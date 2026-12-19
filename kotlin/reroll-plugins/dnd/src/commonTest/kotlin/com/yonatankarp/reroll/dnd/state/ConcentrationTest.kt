package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.BLESSING
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.blessedBy
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.given
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// Concentration: a caster concentrates on one spell at a time, and the effects it keeps up with it last until its
// Concentration ends, on whichever creature they are, whatever turns pass. Two fighters of the party, the player and
// its ally, and a second caster.

private val PLAYER = ActorId.PLAYER
private val OTHER_CASTER = ActorId("cleric-2")

private fun theCasterConcentrating(vararg allyEffects: ActiveEffect) = aFight(
    fighter(PLAYER).copy(concentratingOn = BLESSING),
    fighter(ALLY).copy(effects = allyEffects.toList()),
)

class ConcentrationTest {
    @Test
    fun `beginning to concentrate on a spell marks the caster as concentrating on it`() {
        // Given
        val fight = aFight(fighter(PLAYER), fighter(ALLY))
        val expected = BLESSING

        // When
        val actual = fight.after(DndEvent.ConcentrationStarted(PLAYER, BLESSING)).actors.getValue(PLAYER).concentratingOn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending concentration ends what the caster kept up on another creature`() {
        // Given
        val fight = theCasterConcentrating(*blessedBy(PLAYER).toTypedArray())
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.after(DndEvent.ConcentrationEnded(PLAYER)).effectsOf(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending concentration leaves the caster concentrating on nothing`() {
        // Given
        val fight = theCasterConcentrating()
        val expected: ActiveEffect.Source? = null

        // When
        val actual = fight.after(DndEvent.ConcentrationEnded(PLAYER)).actors.getValue(PLAYER).concentratingOn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending concentration leaves what another caster keeps up`() {
        // Given
        val fight = theCasterConcentrating(*(blessedBy(PLAYER) + blessedBy(OTHER_CASTER)).toTypedArray())
        val expected = blessedBy(OTHER_CASTER)

        // When
        val actual = fight.after(DndEvent.ConcentrationEnded(PLAYER)).effectsOf(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending concentration leaves the caster's effects that last some other way`() {
        // Given
        val prone = given(Condition.Prone, by = PLAYER)
        val fight = theCasterConcentrating(prone, *blessedBy(PLAYER).toTypedArray())
        val expected = listOf(prone)

        // When
        val actual = fight.after(DndEvent.ConcentrationEnded(PLAYER)).effectsOf(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what concentration keeps up outlasts the caster's own turn coming round`() {
        // Given
        val fight = theCasterConcentrating(*blessedBy(PLAYER).toTypedArray())
        val expected = blessedBy(PLAYER)

        // When
        val actual = fight.after(DndEvent.TurnAdvanced, DndEvent.TurnAdvanced).effectsOf(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two creatures concentrating on different spells are not the same`() {
        // Given
        val expected = fighter(PLAYER).copy(concentratingOn = BLESSING)

        // When
        val actual = fighter(PLAYER)

        // Then
        assertNotEquals(expected, actual)
    }
}
