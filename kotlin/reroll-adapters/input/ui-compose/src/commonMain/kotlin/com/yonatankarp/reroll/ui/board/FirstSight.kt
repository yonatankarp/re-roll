package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The plate of the [kinds] of foe the party sees for the first time in the run, laid over the page as a book's plate:
 * up to three of their pictures, drawn from [pictures], "A foe appears" or "Foes appear", and their names, with Continue,
 * which puts it away ([onDone]). It is read out as it shows. A press on the plate itself only puts it away, so nothing
 * hidden under it is taken; any other press or key, which puts it away too, still does what it does.
 */
@Composable
fun FirstSight(kinds: List<Combat.Fighter.Kind>, pictures: Map<PicturePath, ImageBitmap>, onDone: () -> Unit, modifier: Modifier = Modifier) {
    if (kinds.isEmpty()) return
    val kicker = if (kinds.size == 1) A_FOE_APPEARS else FOES_APPEAR
    val names = namesOf(kinds)
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier.widthIn(max = Battle.sightWidth).shadow(Sizes.cardLift, shape).background(Palette.vellum, shape).border(Sizes.line, Palette.accent, shape)
            .pointerInput(onDone) { detectTapGestures { onDone() } }
            .padding(Sizes.margin)
            .semantics {
                contentDescription = "$kicker: $names"
                liveRegion = LiveRegionMode.Polite
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Sizes.near),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
            kinds.take(MOST_PICTURES).forEach { kind ->
                pictures[kind.picture]?.let { Image(it, null, Modifier.size(Battle.sightPicture / kinds.size.coerceAtMost(MOST_PICTURES)), contentScale = ContentScale.Fit) }
            }
        }
        Text(kicker, style = MaterialTheme.typography.titleSmall, color = Palette.muted)
        Text(names, style = MaterialTheme.typography.headlineMedium, color = Palette.accent, textAlign = TextAlign.Center)
        BookButton(CONTINUE, onDone, keycap = ESC)
    }
}

/** The names of [kinds] in a sentence: "A", "A and B", or "A, B and C". */
internal fun namesOf(kinds: List<Combat.Fighter.Kind>): String {
    val names = kinds.map { it.name }
    return if (names.size < 2) names.joinToString() else "${names.dropLast(1).joinToString(", ")} and ${names.last()}"
}

/** The most pictures a plate shows. */
private const val MOST_PICTURES = 3

/** What a plate of one kind of foe says over its name. */
internal const val A_FOE_APPEARS = "A foe appears"

/** What a plate of several kinds of foe says over their names. */
internal const val FOES_APPEAR = "Foes appear"

/** What putting the plate away is called. */
internal const val CONTINUE = "Continue"

/** The key that puts the plate away. */
private const val ESC = "Esc"
