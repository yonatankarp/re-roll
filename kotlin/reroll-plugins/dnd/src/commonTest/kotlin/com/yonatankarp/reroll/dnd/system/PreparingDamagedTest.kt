package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// Steps of preparing spells a damaged save could hold, or the rules reach only by a level in a new class: each lets
// the step pass, asking and preparing nothing, and never throws; and a fighter's first wizard level prepares nothing
// yet, so the wizard's first spells are each the player's to choose.

/** A creature the run does not hold. */
private val NOBODY = ActorId("nobody")

/** A level 1 wizard whose book holds the four spells it prepares, so nothing in it is left to prepare. */
private fun aFullWizard(): DndState = aPartyOf(thePlayerPlaying(wizardPregen(1).built()))

/** What a step gave, its events then the steps it runs or asks next. */
private fun SystemResult<DndEvent, DndFrame, DndResume>.gave() = events to next

/** A step that gave nothing. */
private val NOTHING = emptyList<Occurrence<DndEvent>>() to emptyList<Any>()

class PreparingDamagedTest {
    @Test
    fun `a step of preparing for a creature no longer in the run asks nothing`() {
        // Given
        val party = aFullWizard()

        // When
        val actual = DndFrame.PrepareStep.Reason.entries.map { party.prepareStepped(DndFrame.PrepareStep(NOBODY, it)).gave() }

        // Then
        assertEquals(listOf(NOTHING, NOTHING), actual)
    }

    @Test
    fun `a replace for a creature no longer in the run asks nothing`() {
        // Given
        val party = aFullWizard()

        // When
        val actual = party.prepareReplaced(DndFrame.PrepareReplace(NOBODY, MAGIC_MISSILE.id)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a pick for a creature no longer in the run prepares nothing`() {
        // Given
        val party = aFullWizard()

        // When
        val actual = party.preparePicked(DndFrame.PreparePick(NOBODY, DndFrame.PrepareStep.Reason.LongRest, SHIELD.id, MAGIC_MISSILE.id)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a replace when the book holds nothing unprepared asks nothing, never a choice with no options`() {
        // Given
        val party = aFullWizard()

        // When
        val actual = party.prepareReplaced(DndFrame.PrepareReplace(ActorId.PLAYER, MAGIC_MISSILE.id)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a replace of a spell the wizard has not prepared asks nothing`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(wizardPregen(1).built()).copy(prepared = listOf(SHIELD.id)))

        // When
        val actual = party.prepareReplaced(DndFrame.PrepareReplace(ActorId.PLAYER, MAGIC_MISSILE.id)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a pick after a long rest replacing nothing prepares nothing, as a long rest only swaps`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(wizardPregen(1).built()).copy(prepared = listOf(SHIELD.id)))

        // When
        val actual = party.preparePicked(DndFrame.PreparePick(ActorId.PLAYER, DndFrame.PrepareStep.Reason.LongRest, MAGIC_MISSILE.id, null)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a replace and a pick for a creature with no character ask and prepare nothing`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(wizardPregen(1).built()).copy(build = null, prepared = listOf(SHIELD.id)))

        // When
        val actual = listOf(
            party.prepareReplaced(DndFrame.PrepareReplace(ActorId.PLAYER, SHIELD.id)).gave(),
            party.preparePicked(DndFrame.PreparePick(ActorId.PLAYER, DndFrame.PrepareStep.Reason.Levelled, MAGIC_MISSILE.id, null)).gave(),
        )

        // Then
        assertEquals(listOf(NOTHING, NOTHING), actual)
    }

    @Test
    fun `a pick after a level that replaces a spell prepares nothing, as a level only adds`() {
        // Given: the wizard prepares one of the four its table allows, so one more would fit
        val party = aPartyOf(thePlayerPlaying(wizardPregen(1).built()).copy(prepared = listOf(SHIELD.id)))

        // When
        val actual = party.preparePicked(DndFrame.PreparePick(ActorId.PLAYER, DndFrame.PrepareStep.Reason.Levelled, MAGIC_MISSILE.id, SHIELD.id)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a pick after a long rest in place of a spell the wizard has not prepared prepares nothing and asks nothing`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(wizardPregen(1).built()).copy(prepared = listOf(SHIELD.id)))

        // When
        val actual = party.preparePicked(DndFrame.PreparePick(ActorId.PLAYER, DndFrame.PrepareStep.Reason.LongRest, MAGIC_MISSILE.id, GUIDING_BOLT.id)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a pick of a spell the book does not hold prepares nothing`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(wizardPregen(1).built()).copy(prepared = listOf(SHIELD.id)))

        // When
        val actual = party.preparePicked(DndFrame.PreparePick(ActorId.PLAYER, DndFrame.PrepareStep.Reason.Levelled, GUIDING_BOLT.id, null)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a pick after a level past what the wizard's table prepares prepares nothing`() {
        // Given: the wizard prepares all four its table allows, and the save names the first again
        val party = aFullWizard()

        // When
        val actual = party.preparePicked(DndFrame.PreparePick(ActorId.PLAYER, DndFrame.PrepareStep.Reason.Levelled, MAGIC_MISSILE.id, null)).gave()

        // Then
        assertEquals(NOTHING, actual)
    }

    @Test
    fun `a fighter taking a first wizard level prepares nothing before it, so each spell of its new book is asked`() {
        // Given
        val fighter = thePlayerPlaying(fighterPregen(1).built())
        val expected = listOf(Occurrence.Own(DndEvent.SpellsPrepared(ActorId.PLAYER, emptyList())))

        // When
        val actual = fighter.preparedBeforeLevel(fighter.build!!, WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard taking a level in a class with no spellbook is told nothing prepared before it`() {
        // Given
        val wizard = thePlayerPlaying(wizardPregen(1).built())
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = wizard.preparedBeforeLevel(wizard.build!!, fighterPregen(1).built().lastClass)

        // Then
        assertEquals(expected, actual)
    }
}
