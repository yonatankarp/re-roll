package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The other d20 of a Death Saving Throw with Advantage, kept beside the one that counted: the lower of the two, in
// whichever order they were rolled, and none for a save on one die. The total and what comes of it are the same.

private val PLAYER = ActorId.PLAYER

private val DYING = anAlly(hp = 0)

/** The dying ally's Death Saving Throw on the dice named, with [advantage] or not. */
private fun savingOn(vararg faces: Int, advantage: Boolean) =
    DYING.deathSaving(DndState(listOf(DYING)), ScriptedDice(faces.toList()), SRD_RULEBOOK, advantage)

/** The Death Saving Throw the dying wizard rolls when it spends a Luck Point on it, on the dice named. */
private fun theLuckyWizardsSaveOn(vararg faces: Int): DndEvent.DeathSaveRolled? {
    val fight = anArena(aLuckyWizard().copy(hp = 0) to Square(5, 5), aGoblin() to Square(5, 2))
    val events = ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.DeathSave, Luck.Spent), fight, ScriptedDice(faces.toList())).events
    return events.firstNotNullOfOrNull { (it as? Occurrence.Own)?.event as? DndEvent.DeathSaveRolled }
}

class DeathSaveSetAsideTest {
    @Test
    fun `a death save with advantage on a 3 and a 15 counts the 15 and sets the 3 aside`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(ALLY, face(15), 15, setAside = face(3))))

        // When
        val actual = savingOn(3, 15, advantage = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save with advantage on a 15 and a 3 sets the 3 aside all the same`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(ALLY, face(15), 15, setAside = face(3))))

        // When
        val actual = savingOn(15, 3, advantage = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save on one die sets none aside`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(ALLY, face(9), 9, setAside = null)))

        // When
        val actual = savingOn(9, advantage = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 1 set aside beside a 12 is no failure, even for an ally one failure from death`() {
        // Given
        val nearDeath = DYING.copy(deathSaves = Actor.DeathSaves(0, 2))
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(ALLY, face(12), 12, setAside = face(1))))

        // When
        val actual = nearDeath.deathSaving(DndState(listOf(nearDeath)), ScriptedDice(listOf(1, 12)), SRD_RULEBOOK, advantage = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a luck point spent on a death save sets the lower d20 aside`() {
        // Given
        val expected = face(15) to face(3)

        // When
        val actual = theLuckyWizardsSaveOn(3, 15)?.let { it.counts to it.setAside }

        // Then
        assertEquals(expected, actual)
    }
}
