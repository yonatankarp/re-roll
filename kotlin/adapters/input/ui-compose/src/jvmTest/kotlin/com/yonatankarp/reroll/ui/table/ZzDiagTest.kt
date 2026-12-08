package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ZzDiagTest {
    @Test
    fun `diag switched`() = inADesktopWindow {
        var scene by mutableStateOf("Halt! cries a goblin from the rocks.")
        setContent { BookTheme { Column(Modifier.width(500.dp)) { StoryLines(listOf(Line(Line.Kind.Scene, scene))) } } }
        settled()
        scene = "“Halt!” cries a goblin from the rocks."
        settled()
        shot("zz-quoted-switched", "“Halt!” cries a goblin from the rocks.")
    }

    @Test
    fun `diag direct`() = inADesktopWindow {
        setContent { BookTheme { Column(Modifier.width(500.dp)) { StoryLines(listOf(Line(Line.Kind.Scene, "“Halt!” cries a goblin from the rocks."))) } } }
        settled()
        shot("zz-quoted-direct", "“Halt!” cries a goblin from the rocks.")
    }

    private fun androidx.compose.ui.test.ComposeUiTest.shot(name: String, text: String) {
        val node = onNodeWithText(text).captureToImage()
        val drawn = node.toPixelMap()
        val ink = (0 until drawn.width).sumOf { x -> (0 until drawn.height).count { y -> drawn[x, y].let { it.alpha > 0.5f && it.red - it.green > 0.15f } } }
        assertPicture("$name-${node.width}x${node.height}-ink$ink", node)
    }
}
