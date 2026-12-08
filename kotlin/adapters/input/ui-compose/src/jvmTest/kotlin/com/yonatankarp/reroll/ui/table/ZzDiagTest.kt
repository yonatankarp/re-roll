package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ZzDiagTest {
    @Test
    fun `diag`() = inADesktopWindow {
        setContent { BookTheme { Column(Modifier.width(500.dp)) { StoryLines(listOf(Line(Line.Kind.Scene, THE_ROAD_READS))) } } }
        settled()
        val node = onNodeWithText(THE_ROAD_READS).captureToImage()
        assertPicture("zz-diag-node-${node.width}x${node.height}", node)
        assertPicture("zz-diag-window", window())
    }
}
