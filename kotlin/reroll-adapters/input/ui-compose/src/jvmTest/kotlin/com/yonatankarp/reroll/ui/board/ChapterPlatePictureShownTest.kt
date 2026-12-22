package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChapterOpening
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChapterPlatePictureShownTest {
    private val opening = ChapterOpening("tale:road", requireNotNull(PicturePath.parse("plugins/a/assets/road.png")), "The Tale", "The Road")

    @Test
    fun `the plate draws the chapter's picture`() = inADesktopWindow {
        val picture = ImageBitmap(300, 200)
        Canvas(picture).drawRect(0f, 0f, 300f, 200f, Paint().apply { color = Color.Red })
        setContent { BookTheme { ChapterPlate(opening, picture, {}) } }

        onNodeWithTag(CHAPTER_PICTURE).assertIsDisplayed()
        val drawn = onNodeWithTag(CHAPTER_PICTURE).captureToImage().toPixelMap()
        assertEquals(Color.Red, drawn[drawn.width / 2, drawn.height / 2])
    }
}
