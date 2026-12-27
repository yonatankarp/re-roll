package com.yonatankarp.reroll.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.ui.dice.Die
import com.yonatankarp.reroll.ui.dice.DieShape
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Dice
import com.yonatankarp.reroll.ui.look.Dice.highest
import com.yonatankarp.reroll.ui.look.Dice.lowest
import com.yonatankarp.reroll.ui.look.Dice.plain
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test

/**
 * The game's own dice at rest on the page, each under its name, as pictures at a desktop's 1280 by 800 and a phone's
 * 400 by 860: the d6, d8, d10, d12 and d20, each once on a middle face in the cover's dark, once gilt on its highest and
 * once dark on its lowest. Nothing throws the d6 to d12 yet, so this is where they are seen. Each is compared with its
 * committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class DieShapesPicturesTest {
    @Test
    fun `the dice at rest on a desktop`() = inADesktopWindow { pictured("dice-shapes-desktop") }

    @Test
    fun `the dice at rest on a phone`() = onAPhone { pictured("dice-shapes-phone") }

    private fun ComposeUiTest.pictured(expected: String) {
        // Given
        setContent { BookTheme { TheDice() } }

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Composable
    private fun TheDice() {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(Sizes.apart),
            verticalArrangement = Arrangement.spacedBy(Sizes.apart),
        ) {
            listOf(Palette.plain to { shape: DieShape -> shape.sides / 2 + 1 }, Palette.highest to DieShape::sides, Palette.lowest to { _: DieShape -> 1 })
                .forEach { (body, face) ->
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                        SHAPES.forEach { shape ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Die(face(shape), thrown = 1f, body = body, modifier = Modifier.size(Dice.setAside), shape = shape)
                                Text("d${shape.sides}", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
        }
    }

    private companion object {
        val SHAPES = listOf(DieShape.D6, DieShape.D8, DieShape.D10, DieShape.D12, DieShape.D20)
    }
}
