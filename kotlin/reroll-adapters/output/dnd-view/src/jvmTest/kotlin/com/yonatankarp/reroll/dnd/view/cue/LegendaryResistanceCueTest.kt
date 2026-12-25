package com.yonatankarp.reroll.dnd.view.cue

import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.LEGENDARY_GOBLINS
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SRD_ARMOUR
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_MONSTERS
import com.yonatankarp.reroll.dnd.system.SRD_SHIELDS
import com.yonatankarp.reroll.dnd.system.SRD_WEAPONS
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.LAIR_LEGENDARY_GOBLIN
import com.yonatankarp.reroll.dnd.system.TWICE_LEGENDARY_GOBLIN
import com.yonatankarp.reroll.dnd.system.aLegendaryGoblin
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.aResistanceSpent
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.board.HOLLIS
import com.yonatankarp.reroll.dnd.view.board.aFightOn
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A save turned into a success by Legendary Resistance plays on the board from the use spent alone, so one failed with
// no roll, as while Paralyzed, plays too: Hollis facing a goblin warrior made up with Legendary Resistance.

// The SRD's fighter and monsters, with the goblins made up with Legendary Resistance.
private val THE_ARENA_VIEW = when (
    val result = Rulebook.of(listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + LEGENDARY_GOBLINS, SrdItems.catalogue)
) {
    is Rulebook.Result.Built -> DndView(result.rulebook, ShippedWords)
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** Hollis on 5,5 facing a legendary goblin on 5,4, made up with it as [goblin] says, in its lair where [inItsLair]. */
private fun hollisFacing(goblin: Actor = aLegendaryGoblin(), inItsLair: Boolean = false): DndState =
    aFightOn(openGround(10, 10), HOLLIS to Square(5, 5), goblin to Square(5, 4), lair = goblin.id.takeIf { inItsLair })

// The made-up stat block prints no name, so the line names the goblin by its id.
private const val SAID = "goblin uses legendary resistance."

class LegendaryResistanceCueTest {
    @Test
    fun `a use of legendary resistance plays with none left of one`() {
        // Given
        val expected = Cue.LegendaryResistance(GOBLIN, 0, SAID)

        // When
        val actual = THE_ARENA_VIEW.cue(Occurrence.Own(aResistanceSpent()), hollisFacing())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a use of legendary resistance plays with the one left of two`() {
        // Given
        val expected = Cue.LegendaryResistance(GOBLIN, 1, SAID)

        // When
        val actual = THE_ARENA_VIEW.cue(Occurrence.Own(aResistanceSpent()), hollisFacing(aLegendaryGoblin(statBlock = TWICE_LEGENDARY_GOBLIN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a use of legendary resistance in its lair plays with the one left of its higher count there`() {
        // Given: once a day, twice in its lair
        val expected = Cue.LegendaryResistance(GOBLIN, 1, SAID)

        // When
        val actual = THE_ARENA_VIEW.cue(
            Occurrence.Own(aResistanceSpent()),
            hollisFacing(aLegendaryGoblin(statBlock = LAIR_LEGENDARY_GOBLIN), inItsLair = true),
        )

        // Then
        assertEquals(expected, actual)
    }
}
