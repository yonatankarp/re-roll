package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.RefusingChest
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveName
import kotlin.test.Test
import kotlin.test.assertEquals

// Throwing saves away: two saves of the haunted house from bot-3.
class DeleteSaveTest {
    private val keeping = Keeping()
    private val footsteps = SaveName(HAUNTED_HOUSE, "footsteps")
    private val cellar = SaveName(HAUNTED_HOUSE, "cellar")

    init {
        val inTheHallway = keeping.aRunOf(HAUNTED_HOUSE, "bot-3")
        SaveRunService(keeping.chest)(inTheHallway, footsteps.name)
        SaveRunService(keeping.chest)(inTheHallway, cellar.name)
    }

    @Test
    fun `a save thrown away is no longer kept while the others are`() {
        // Given
        val expected = setOf(cellar)

        // When
        DeleteSaveService(keeping.chest)(footsteps)
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save thrown away is told as gone`() {
        // Given
        val expected = Deleted.Gone

        // When
        val actual = DeleteSaveService(keeping.chest)(footsteps)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the saves cannot throw away is told why`() {
        // Given
        val expected = Deleted.NotDeleted("The disk is read only")

        // When
        val actual = DeleteSaveService(RefusingChest(undeleted = expected))(footsteps)

        // Then
        assertEquals(expected, actual)
    }
}
