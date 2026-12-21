package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero made on the sheet that goes by no name, as one of a class with no hero's name of its own begins: its sheet
// and its rolls call it by its species and class.

/** A run whose hero, an elf fighter made on the sheet, was chosen under no name. */
private val NAMELESS = aNewRun().apply(
    DndEvent.CharacterChosen(ActorId.PLAYER, fighterPregen(1, species = ELF).built(), SRD_FIGHTER.equipment, 12),
)

class NamelessHeroTest {
    @Test
    fun `a hero who goes by no name is titled on its sheet by its species and class`() {
        // Given
        val expected = "Elf Fighter"

        // When
        val actual = THE_VIEW.party(NAMELESS).first { it.actor == ActorId.PLAYER }.title

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero who goes by no name rolls under its species and class`() {
        // Given
        val expected = "Elf Fighter"

        // When
        val actual = THE_VIEW.roll(
            DndEvent.RollReported(ActorId.PLAYER, requireNotNull(D20Face.parse(9)), 9, Against.Check(Dc.of(10))),
            NAMELESS,
        )?.let(Roll::actor)

        // Then
        assertEquals(expected, actual)
    }
}
