package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The leather bar across the top of every screen: the game's name, the text size a step down and up ([onTextSize]),
 * then, on a desktop or a tablet, Sound ([onSound]) and About ([onAbout]); on a phone, where the bar is narrow, the two
 * are one button, Settings ([onSettings]). During a run with a party, the figures the [player]'s sheet keeps in view,
 * such as hit points, stand after the name, the hero's own name before them on a desktop or a tablet and only the first
 * figure on a phone. The name keeps to one line, smaller where a narrow window and large text leave it too little
 * room, and cut short below the size of a button's label, so the bar keeps its height and every button its place. At
 * an end of the text sizes, its button stays where the keyboard left it, said to be unavailable, and does nothing.
 */
@Composable
fun TopBar(
    textSize: TextSize,
    onTextSize: (TextSize) -> Unit,
    width: WidthClass,
    onSound: () -> Unit,
    onAbout: () -> Unit,
    onSettings: () -> Unit,
    player: Sheet? = null,
) {
    Column(Modifier.fillMaxWidth().background(Palette.leather)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                Modifier.widthIn(max = Sizes.page).fillMaxWidth().padding(horizontal = Sizes.margin, vertical = Sizes.near),
                horizontalArrangement = Arrangement.spacedBy(Sizes.near),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Re-roll",
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = MaterialTheme.typography.labelLarge.fontSize,
                        maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
                    ),
                )
                player?.let { PlayerFigures(it, width, Modifier.weight(1f, fill = false)) }
                val smaller = textSize.smaller
                val larger = textSize.larger
                BookButton("A−", { smaller?.let(onTextSize) }, look = ButtonLook.Leather, enabled = smaller != null, description = "A− Smaller text")
                BookButton("A+", { larger?.let(onTextSize) }, look = ButtonLook.Leather, enabled = larger != null, description = "A+ Larger text")
                when (width) {
                    WidthClass.Phone -> BookButton(
                        "Settings", onSettings, look = ButtonLook.Leather,
                        description = "Settings: the volume, what is heard, and about the game",
                    )
                    WidthClass.Tablet, WidthClass.Desktop -> {
                        BookButton("Sound", onSound, look = ButtonLook.Leather, description = "Sound: the volume and what is heard")
                        BookButton("About", onAbout, look = ButtonLook.Leather)
                    }
                }
            }
        }
        HorizontalDivider(thickness = Sizes.ring, color = Palette.leatherGold)
    }
}

/**
 * The figures [player]'s sheet keeps in view, read out together, after the hero's name where [width] has room for it,
 * on one line cut short where the bar's buttons leave too little room.
 */
@Composable
private fun PlayerFigures(player: Sheet, width: WidthClass, modifier: Modifier) {
    val figures = when (width) {
        WidthClass.Phone -> player.summary.take(1).map { "${it.label} ${it.value}" }
        WidthClass.Tablet, WidthClass.Desktop -> listOf(player.title) + player.summary.map { "${it.label} ${it.value}" }
    }
    Text(
        figures.joinToString("  "),
        modifier.semantics { contentDescription = figures.joinToString(", ") },
        color = Palette.leatherInk,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
