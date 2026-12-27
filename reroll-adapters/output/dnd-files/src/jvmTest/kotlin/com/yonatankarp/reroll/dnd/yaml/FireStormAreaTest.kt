package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// Fire Storm's storm is up to ten joined 10-foot cubes, at most 40 squares of the grid. srd52 writes it as one cube no
// larger than those cubes allow: 30 feet a side, 36 squares, which nine of them always cover. A cube aimed at a point
// with damage on a save isn't played yet, so the spell is told by its targeting.

private const val SQUARE = 5

class FireStormAreaTest {
    @Test
    fun `srd52 fire storm's cube spans 36 squares, within the 40 its ten cubes reach`() {
        // Given
        val expected = 36

        // When
        val spell = readYaml(SRD52.resolve("spells/core.yaml").readText()).items.map { it.map }
            .single { it["id"].text == "srd52:spell/fire-storm" }
        val side = requireNotNull(spell["activation"]["targeting"]["area"]["radius"].number).toInt()
        val actual = (side / SQUARE) * (side / SQUARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire storm is told by its targeting until a cube at a point dealing damage on a save plays`() {
        // Given
        val expected = NotPlayedYet("activation.targeting", "targeting") to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/fire-storm").let { it.notPlayed.last() to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
