package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChapterOpening
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ChapterPlatePicturesTest {
    @Test
    fun `a title page on a desktop`() = inADesktopWindow { pictured("chapter-plate-desktop") }

    @Test
    fun `a title page on a phone held upright`() = onAPhone { pictured("chapter-plate-phone") }

    // The v2 runner queues coroutines, which these tests were not written for.
    @Suppress("DEPRECATION")
    @Test
    fun `a title page on a phone held sideways`() = runDesktopComposeUiTest(860, 400) { pictured("chapter-plate-phone-sideways") }

    private fun ComposeUiTest.pictured(name: String) {
        // A made-up picture, larger than a phone, its frame showing that it is drawn whole.
        val picture = ImageBitmap(1200, 800)
        val canvas = Canvas(picture)
        canvas.drawRect(0f, 0f, 1200f, 800f, Paint().apply { color = Color.DarkGray })
        canvas.drawCircle(Offset(600f, 400f), Size(600f, 600f).width / 2, Paint().apply { color = Color.LightGray })
        val opening = ChapterOpening("tale:road", requireNotNull(PicturePath.parse("plugins/a/assets/road.png")), "The Tale", "The Road Below")
        setContent { BookTheme { ChapterPlate(opening, picture, {}) } }
        assertPicture(name, window())
    }
}
