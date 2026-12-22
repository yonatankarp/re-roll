package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.ChapterOpening
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/** A chapter's title page over the play page, closed by a press anywhere on it. It never takes the keyboard. */
@Composable
fun ChapterPlate(opening: ChapterOpening, picture: ImageBitmap?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(Palette.vellum)
            .pointerInput(onDone) { detectTapGestures { onDone() } }
            .padding(Sizes.margin)
            .semantics {
                contentDescription = "${opening.adventureTitle}: ${opening.sceneTitle}"
                liveRegion = LiveRegionMode.Polite
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Sizes.near, Alignment.CenterVertically),
    ) {
        Text(opening.adventureTitle, style = MaterialTheme.typography.titleSmall, color = Palette.muted)
        Text(opening.sceneTitle, style = MaterialTheme.typography.headlineMedium, color = Palette.accent, textAlign = TextAlign.Center)
        // The picture takes what the words and the button leave, so all fit a short screen.
        picture?.let { Image(it, null, Modifier.weight(1f, fill = false).testTag(CHAPTER_PICTURE), contentScale = ContentScale.Fit) }
        BookButton(CONTINUE, onDone, Modifier.focusProperties { canFocus = false }, keycap = ESC_KEY)
    }
}

internal const val CHAPTER_PICTURE = "chapter-picture"
private const val ESC_KEY = "Esc"
