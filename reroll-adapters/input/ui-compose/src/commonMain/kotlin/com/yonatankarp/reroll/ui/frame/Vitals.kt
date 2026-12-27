package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Constraints
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Medallion
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * The hero's vitals, a pill sunk into the leather: the [player]'s medallion, name and the figures their sheet keeps in
 * view, such as hit points, read out together, each figure by its label. The figures take only the room the name
 * leaves: each by its label where that fits, its value alone where only that does (labels still read out), and left out whole where even that
 * would be cut short, so no figure is half read. Once the hero has died ([GameBar.fallen]) it says so in their place. Pressed, it opens the
 * party's sheets as Party does, where the [game] has any.
 */
@Composable
internal fun Vitals(player: Sheet, game: GameBar) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val scheme = Palette
    // A hero who has died shows that, not the last figures the sheet kept.
    val figures = if (game.fallen) listOf(FALLEN to FALLEN) else player.summary.map { "${it.label} ${it.value}" to it.value }
    val read = (listOf(player.title) + figures.map { it.first }).joinToString(", ")
    val key = LocalKeyNames.current?.takeIf { game.party }?.command(FrameShortcut.Party.letter)
    val hovered by presses.collectIsHoveredAsState()
    val open = { if (game.party) game.intents.toggleParty() }
    Box(propagateMinConstraints = true) {
        key?.let { KeyTip("Party ($it)", hovered || focused) }
        Layout(
            content = {
                Medallion(player.title, Sizes.smallMedallion, picture = game.portrait)
                Text(player.title, color = scheme.leatherInk, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(figures.joinToString(" · ") { it.first }, color = scheme.leatherInk, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                Text(figures.joinToString(" · ") { it.second }, color = scheme.leatherInk, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            },
            modifier = Modifier.focusRing(focused, CircleShape, scheme.focusDark)
                .heightIn(min = Sizes.fingertip)
                .background(scheme.leatherDeep, CircleShape)
                .border(Sizes.line, if (focused) scheme.gold else scheme.leatherRing, CircleShape)
                .hoverable(presses)
                .clickable(presses, indication = null, onClick = open)
                .clearAndSetSemantics {
                    this[SemanticsProperties.ContentDescription] = listOfNotNull(read, key)
                    role = Role.Button
                    onClick {
                        open()
                        true
                    }
                }
                .padding(start = Sizes.near / 2, end = Sizes.margin),
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val gap = Sizes.apart.roundToPx()
            val medallion = measurables[0].measure(loose)
            // Asked how wide it would be with all the room it wants (as the bar asks), the name has no bound either.
            val nameRoom = if (constraints.hasBoundedWidth) (constraints.maxWidth - medallion.width - gap).coerceAtLeast(0) else Constraints.Infinity
            val name = measurables[1].measure(loose.copy(maxWidth = nameRoom))
            val room = constraints.maxWidth - medallion.width - name.width - gap * 2
            val figures = measurables.drop(2).firstOrNull { figures.isNotEmpty() && it.maxIntrinsicWidth(constraints.maxHeight) <= room }?.measure(loose)
            val height = maxOf(medallion.height, name.height, figures?.height ?: 0, constraints.minHeight)
            val width = medallion.width + gap + name.width + (figures?.let { it.width + gap } ?: 0)
            layout(width, height) {
                medallion.placeRelative(0, (height - medallion.height) / 2)
                name.placeRelative(medallion.width + gap, (height - name.height) / 2)
                figures?.placeRelative(medallion.width + gap + name.width + gap, (height - figures.height) / 2)
            }
        }
    }
}

/** What the vitals say in place of the figures once the hero has died. */
internal const val FALLEN = "Fallen"
