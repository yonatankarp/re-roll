package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.creation.YOUR_HERO
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The fit check itself, on the book's own type: each way a text can fail to fit is told, and text that fits, a page under
// a drawer, text scrolled out of view and text only measured are not.
@OptIn(ExperimentalTestApi::class)
class FitCheckTest {
    @Test
    fun `text that fits is told of nothing`() = told(emptyList()) {
        Column {
            Text(WORDS)
            Text(OTHER)
        }
    }

    @Test
    fun `words taller than their box are told cut off below`() = told(listOf("cut off below: $WORDS")) {
        Text(WORDS, Modifier.width(NARROW).height(LOW))
    }

    @Test
    fun `words past the lines they may take are told cut off`() = told(listOf("cut off past its last line: $WORDS")) {
        Text(WORDS, Modifier.width(NARROW), maxLines = 1)
    }

    @Test
    fun `a text measured but never placed is not told`() = told(emptyList()) {
        // As a slot measured to size others by: a text too tall for its box, measured, never placed.
        Layout({ Text(WORDS, Modifier.width(NARROW).height(LOW)) }) { measurables, constraints ->
            measurables.forEach { it.measure(constraints) }
            layout(constraints.maxWidth, 0) {}
        }
    }

    @Test
    fun `words cut short with an ellipsis are told`() = told(listOf("cut short: $WORDS")) {
        Text(WORDS, Modifier.width(NARROW), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    // A line that may not wrap is laid out wrapped as the semantics read it back, so it is told cut off below.
    @Test
    fun `a line that may not wrap is told cut off`() = told(listOf("cut off below: $WORDS")) {
        Text(WORDS, Modifier.width(NARROW), softWrap = false)
    }

    @Test
    fun `a text a clipped box cuts off is told`() = told(listOf("out of its container: $OTHER")) {
        Box(Modifier.offset(y = DOWN).size(WIDE, LOW).clipToBounds()) { Text(OTHER, Modifier.requiredHeight(TALL)) }
    }

    @Test
    fun `a text past the windows foot is told`() = told(listOf("out of the window: $WORDS")) {
        Text(WORDS, Modifier.offset(y = BELOW_THE_WINDOW))
    }

    @Test
    fun `a text past the windows side is told`() = told(listOf("out of the window: $WORDS")) {
        Text(WORDS, Modifier.offset(x = PAST_THE_SIDE))
    }

    @Test
    fun `two texts over each other are told`() = told(listOf("overlap: $WORDS / $OTHER")) {
        Box {
            Text(WORDS)
            Text(OTHER)
        }
    }

    @Test
    fun `a drawer over the page is not an overlap`() = told(emptyList()) {
        Box {
            Text(WORDS)
            Box(Modifier.semantics { paneTitle = PANE }) { Text(OTHER) }
        }
    }

    @Test
    fun `the hero card is no layer, so a text over it is told`() = told(listOf("overlap: $WORDS / $OTHER")) {
        Box {
            Text(WORDS)
            Box(Modifier.semantics { paneTitle = YOUR_HERO }) { Text(OTHER) }
        }
    }

    @Test
    fun `text scrolled out of view is not cut off`() = told(emptyList()) {
        Column(Modifier.height(LOW).verticalScroll(rememberScrollState())) { repeat(LINES) { Text("$OTHER $it") } }
    }

    @Test
    fun `a text outside the box it must lie in is told`() = told(listOf("outside its $BOX: $OTHER"), inside = BOX) {
        Box(Modifier.offset(y = DOWN).size(WIDE, LOW).testTag(BOX)) { Text(OTHER, Modifier.requiredHeight(TALL)) }
    }

    /** What [textsThatDoNotFit] tells of [content], each said by its kind and words alone. */
    private fun told(expected: List<String>, inside: String? = null, content: @Composable () -> Unit) = inADesktopWindow {
        // Given
        setContent { BookTheme { Box(Modifier.fillMaxSize()) { content() } } }
        settled()

        // When
        val actual = textsThatDoNotFit(inside).map { it.replace(Regex(" \\([^)]*\\)"), "") }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val WORDS = "Corisande Ashvale throws the Dagger of Returning"
        const val OTHER = "Bramwell Underbough"
        const val PANE = "Drawer"
        const val BOX = "box"
        const val LINES = 40
        val NARROW = 60.dp
        val LOW = 10.dp
        val TALL = 40.dp
        val WIDE = 400.dp
        val DOWN = 100.dp
        val BELOW_THE_WINDOW = 900.dp
        val PAST_THE_SIDE = 1250.dp
    }
}
