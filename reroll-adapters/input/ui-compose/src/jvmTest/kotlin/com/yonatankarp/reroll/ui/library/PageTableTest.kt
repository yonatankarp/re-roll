package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.library.PageBlock.Cell
import com.yonatankarp.reroll.ui.library.PageBlock.Run
import com.yonatankarp.reroll.ui.library.PageBlock.Table
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's table on a narrow page: its columns share the room, and one too wide for it scrolls sideways.
@OptIn(ExperimentalTestApi::class)
class PageTableTest {
    private fun tableOf(vararg header: String, row: List<String>) =
        Table(header.map { Cell(listOf(Run(it))) }, listOf(row.map { Cell(listOf(Run(it))) }))

    @Test
    fun `a table whose longest words fit keeps to the room by wrapping its long cells`() = onAPhone {
        // Given
        val long = "The wolf has Advantage on attack rolls against a creature if one of its allies is near"
        setContent { BookTheme { Box(Modifier.width(ROOM.dp)) { PageTable(tableOf("Trait", "Says", row = listOf("Pack Tactics", long))) } } }
        val expected = true

        // When
        val actual = onNodeWithText(long).getBoundsInRoot().right <= ROOM.dp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table whose longest words do not fit runs past the room to be scrolled`() = onAPhone {
        // Given
        val words = (1..8).map { "Unfoldingly$it" }
        setContent { BookTheme { Box(Modifier.width(ROOM.dp)) { PageTable(tableOf(*words.toTypedArray(), row = words.map { "${it}th" })) } } }
        val expected = true

        // When
        val last = onNodeWithText(words.last()).fetchSemanticsNode()
        val actual = last.positionInRoot.x + last.size.width > with(density) { ROOM.dp.toPx() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a column is as wide as its widest cell so the rows line up`() = onAPhone {
        // Given
        val table = Table(listOf(Cell(listOf(Run("Ability"))), Cell(listOf(Run("Score")))), listOf(listOf(Cell(listOf(Run("Str"))), Cell(listOf(Run("14"))))))
        setContent { BookTheme { Box(Modifier.width(ROOM.dp)) { PageTable(table) } } }
        val expected = onNodeWithText("Score").getBoundsInRoot().left

        // When
        val actual = onNodeWithText("14").getBoundsInRoot().left

        // Then
        assertEquals(expected, actual)
    }
}

// The width of the page the tables are set in, as narrow as a phone's column.
private const val ROOM = 300
