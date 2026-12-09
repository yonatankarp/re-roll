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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The leather bar across the top of every screen: the game's name, the text size a step down and up ([onTextSize]),
 * then, on a desktop or a tablet, Sound ([onSound]) and About ([onAbout]); on a phone, where the bar is narrow, the two
 * are one button, Settings ([onSettings]). During a run with a party, the figures the [player]'s sheet keeps in view,
 * such as hit points, stand after the name, the hero's own name before them on a desktop or a tablet and only the first
 * figure's value on a phone, left out where the name at its full size leaves them too little room. The name keeps to
 * one line, smaller where a narrow window and large text leave it too little room, and cut short below the size of a
 * button's label, so the bar keeps its height and every button its place. At an end of the text sizes, its button
 * stays where the keyboard left it, said to be unavailable, and does nothing.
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
                NameAndFigures(player, width, Modifier.weight(1f))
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
 * The game's name and, after it, the [player]'s figures, which take only the room the name leaves at its full size and
 * are left out whole where they would be cut short, so the name is never squeezed for them and no figure is half read.
 */
@Composable
private fun NameAndFigures(player: Sheet?, width: WidthClass, modifier: Modifier) {
    Layout(
        content = {
            Text(
                "Re-roll",
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = MaterialTheme.typography.labelLarge.fontSize,
                    maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
                ),
            )
            player?.let { PlayerFigures(it, width) }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val name = measurables[0].measure(loose)
        val gap = Sizes.near.roundToPx()
        val room = constraints.maxWidth - name.width - gap
        val figures = measurables.getOrNull(1)
            ?.takeIf { it.maxIntrinsicWidth(constraints.maxHeight) <= room }
            ?.measure(loose.copy(maxWidth = room))
        val height = maxOf(name.height, figures?.height ?: 0)
        layout(constraints.maxWidth, height) {
            name.placeRelative(0, (height - name.height) / 2)
            figures?.placeRelative(constraints.maxWidth - figures.width, (height - figures.height) / 2)
        }
    }
}

/**
 * The figures [player]'s sheet keeps in view, read out together: after the hero's name on a desktop or a tablet, and on
 * a phone, where the bar is narrow, only the first figure's value, its label still read out.
 */
@Composable
private fun PlayerFigures(player: Sheet, width: WidthClass) {
    val read = when (width) {
        WidthClass.Phone -> player.summary.take(1).map { "${it.label} ${it.value}" }
        WidthClass.Tablet, WidthClass.Desktop -> listOf(player.title) + player.summary.map { "${it.label} ${it.value}" }
    }
    val shown = when (width) {
        WidthClass.Phone -> player.summary.take(1).map { it.value }
        WidthClass.Tablet, WidthClass.Desktop -> read
    }
    Text(
        shown.joinToString("  "),
        Modifier.semantics { contentDescription = read.joinToString(", ") },
        color = Palette.leatherInk,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
    )
}
