package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Faerie Fire at 12,5 from the wizard on 5,5: the cube spans columns 11 to 14 of rows 4 to 7, and each creature
// in it saves in the Initiative order.

private val AIMED = Square(12, 5)

private val G1 = goblinNumbered(1)
private val G2 = goblinNumbered(2)

private fun theWizardAmong(vararg others: Pair<Actor, Square>, wizard: Actor = anOutliningWizard()) =
    anArena(wizard to THE_WIZARDS_SQUARE, *others)

/** The saves made against Faerie Fire aimed at [square] on d20s showing [faces], and what they leave. */
private fun DndState.outlining(square: Square, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(faerieFireAimedAt(square), *faces).events.filter {
        it is Occurrence.Own && (it.event is DndEvent.RollReported || it.event is DndEvent.EffectAdded)
    }

class FaerieFireCastTest {
    @Test
    fun `it spends the slot, holds the wizard's concentration, and outlines the goblin that fails its save, not the one that makes it`() {
        // Given
        val fight = theWizardAmong(aGoblin(G1) to Square(12, 5), aGoblin(G2) to Square(13, 6))
        val expected = ENTANGLE_PAID + Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, OUTLINING)) +
            savingAgainstFaerieFire(G1, 10, 12) + outlined(G1) + savingAgainstFaerieFire(G2, 11, 13)

        // When
        val actual = fight.played(faerieFireAimedAt(AIMED), 10, 11).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend in the cube saves too and is outlined on a failure`() {
        // Given
        val fight = theWizardAmong(anAlly() to Square(13, 5))
        val expected = outlined(ALLY)

        // When
        val actual = fight.outlining(AIMED, 2).drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with magic resistance saves on the higher of two d20s and is not outlined`() {
        // Given
        val fight = theWizardAmong(aGoblin(G1, statBlock = MAGIC_RESISTANT_GOBLIN) to Square(12, 5))
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.played(faerieFireAimedAt(AIMED), 2, 15).events.owned().filterIsInstance<DndEvent.EffectAdded>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aimed over the wizard itself it catches its caster too`() {
        // Given
        val fight = theWizardAmong(aGoblin(G1) to Square(20, 20))
        val expected = outlined(ActorId.PLAYER)

        // When
        val actual = fight.outlining(THE_WIZARDS_SQUARE, 2).drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin on the cube's south-east corner saves and one a square past it does not`() {
        // Given
        val fight = theWizardAmong(aGoblin(G1) to Square(14, 7), aGoblin(G2) to Square(15, 7))
        val expected = listOf(savingAgainstFaerieFire(G1, 11, 13))

        // When
        val actual = fight.outlining(AIMED, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 2 slot its light is a level 2 spell's`() {
        // Given
        val fight = theWizardAmong(aGoblin(G1) to Square(12, 5), wizard = anOutliningWizard(level = 3))
        val expected = outlined(G1, level = 2)

        // When
        val actual = fight.played(faerieFireAimedAt(AIMED, slot = 2), 2).events.filter { it is Occurrence.Own && it.event is DndEvent.EffectAdded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an outlined goblin sheds dim light as far as 10 feet round it`() {
        // Given
        val fight = anArena(
            anOutliningWizard() to THE_WIZARDS_SQUARE, aGoblin(effects = outlinedBy()) to Square(12, 5), terrain = UNLIT_GROUND,
        )
        val expected = listOf(Light.Dim, Light.Dim, Light.Dark)

        // When
        val actual = fight.lightOn(Square(12, 5), Square(14, 5), Square(15, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the outline and its light both end with the wizard's concentration`() {
        // Given
        val fight = theWizardAmong(aGoblin(G1) to Square(12, 5)).let { it.after(it.played(faerieFireAimedAt(AIMED), 2).events) }
        val expected = outlinedBy() to emptyList<Any>()

        // When
        val ended = fight.after(listOf(Occurrence.Own(DndEvent.ConcentrationEnded(ActorId.PLAYER))))
        val actual = fight.actors.getValue(G1).effects to ended.actors.getValue(G1).effects

        // Then
        assertEquals(expected, actual)
    }
}
