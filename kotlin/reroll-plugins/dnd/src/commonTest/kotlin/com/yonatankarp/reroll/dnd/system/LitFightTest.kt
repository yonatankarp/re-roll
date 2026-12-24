package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.built
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.grid.ground.LightSource
import com.yonatankarp.reroll.dnd.grid.marksOf
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight in a dark cellar, lit by a brazier on 0,0 shedding Bright Light 5 feet round it and no Dim Light: the party
// starts on 0,1, beside it, and a goblin warrior on 4,1.
//   xxxxx
//   xxxxx

private val THE_CELLAR = listOf("xxxxx", "xxxxx")

private val THE_BRAZIER = LightSource(Square(0, 0), bright = 5, dim = 0)

private fun theCellar(sunlight: Boolean): DndEncounter {
    val map = Battlemap.of(5, 2, marksOf(THE_CELLAR), listOf(Square(0, 1)), listOf(Square(4, 1)), lights = listOf(THE_BRAZIER)).built()
    return when (val result = DndEncounter.of(Encounter.Id("cellar"), listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 1)), map, null, sunlight)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> error("Refused: ${result.findings}")
    }
}

/** The light on each square of the cellar as its fight starts, row by row: B Bright, X Darkness. */
private fun lightAsTheFightStarts(encounter: DndEncounter): List<String> {
    val terrain = checkNotNull(aRunAs(SRD_FIGHTER).fighting(encounter, "cellar").combat).terrain
    return THE_CELLAR.indices.map { y ->
        THE_CELLAR[y].indices.joinToString("") { x ->
            when (terrain.light(Square(x, y))) {
                Light.Bright -> "B"
                Light.Dim -> "D"
                Light.Dark -> "X"
            }
        }
    }
}

class LitFightTest {
    @Test
    fun `a fight in a dark cellar starts lit by its brazier`() {
        // Given
        val expected = listOf("BBXXX", "BBXXX")

        // When
        val actual = lightAsTheFightStarts(theCellar(sunlight = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under the sky in daylight the brazier lights its squares dim and no brighter, so none is taken for sunlight`() {
        // Given
        val expected = listOf("DDXXX", "DDXXX")

        // When
        val actual = lightAsTheFightStarts(theCellar(sunlight = true))

        // Then
        assertEquals(expected, actual)
    }
}
