package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Drawer
import kotlin.test.Test
import kotlin.test.assertEquals

// The player asks to see their content folder.
class OpenContentFolderTest {
    @Test
    fun `the content folder is shown once each time it is asked for`() {
        // Given
        val folder = Drawer()
        val expected = 2

        // When
        val open = OpenContentFolderService(folder)
        open()
        open()
        val actual = folder.shown

        // Then
        assertEquals(expected, actual)
    }
}
