package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A dying survivor's Death Saving Throws: two d20s with the higher kept, and a kept 18 or 19 has the benefit of a 20.

private val PLAYER = ActorId.PLAYER

/** The dying player as [build], with [exhaustion] levels of Exhaustion, making its Death Saving Throw on [faces]. */
private fun savingAs(build: CharacterBuild, vararg faces: Int, exhaustion: Int = 0): List<Occurrence<DndEvent>> {
    val dying = thePlayer(SRD_FIGHTER).copy(build = build, hp = 0, exhaustion = Actor.Exhaustion.of(exhaustion))
    val fight = anArena(dying to Square(5, 5), aGoblin() to Square(5, 1))
    return ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.DeathSave), fight, ScriptedDice(faces.toList())).events
}

private fun rolled(counts: Int, total: Int, setAside: Int?, natural: Int? = null): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(counts), total, setAside?.let(::face), natural?.let(::face))))

class SurvivorDeathSaveTest {
    @Test
    fun `a survivor rolls two d20s and keeps the higher`() {
        // Given
        val expected = rolled(counts = 12, total = 12, setAside = 3)

        // When
        val actual = savingAs(aFighterKnowing(SURVIVOR), 3, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an 18 counts as a 20, and is told as the 18 it was`() {
        // Given
        val expected = rolled(counts = 20, total = 20, setAside = 4, natural = 18)

        // When
        val actual = savingAs(aFighterKnowing(SURVIVOR), 18, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 20 is a 20, with no other face to tell`() {
        // Given
        val expected = rolled(counts = 20, total = 20, setAside = 4)

        // When
        val actual = savingAs(aFighterKnowing(SURVIVOR), 20, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 17 counts as itself`() {
        // Given
        val expected = rolled(counts = 17, total = 17, setAside = 4)

        // When
        val actual = savingAs(aFighterKnowing(SURVIVOR), 17, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion takes two a level off the 20 an 18 counts as`() {
        // Given
        val expected = rolled(counts = 20, total = 18, setAside = 4, natural = 18)

        // When
        val actual = savingAs(aFighterKnowing(SURVIVOR), 4, 18, exhaustion = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter without the feature rolls one d20, and an 18 is an 18`() {
        // Given
        val expected = rolled(counts = 18, total = 18, setAside = null)

        // When
        val actual = savingAs(aFighterKnowing(), 18)

        // Then
        assertEquals(expected, actual)
    }
}
