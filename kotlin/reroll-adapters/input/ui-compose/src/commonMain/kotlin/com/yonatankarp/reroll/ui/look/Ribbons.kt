package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A folio's ribbon tabs, hanging from its top edge, one for each of [tabs] with its [label], read out as a tab by its
 * [description] and whether it is the one [open]: that one in the accent with its words in the cream, the others on the
 * band in the accent. A press opens a tab ([onOpen]); the left and right arrows, and Ctrl with Tab (and Shift, back),
 * open the one beside it, round from the last to the first, and take the keyboard's focus to it. [opened] is laid on
 * the open tab, so a folio can hand it the keyboard as it opens. A tab [marked] wears a small dot after its words, such as a
 * member with something waiting for them; its [description] should say why.
 */
@Composable
fun <T> Ribbons(
    tabs: List<T>,
    open: T,
    label: (T) -> String,
    onOpen: (T) -> Unit,
    modifier: Modifier = Modifier,
    opened: FocusRequester? = null,
    description: (T) -> String = label,
    marked: (T) -> Boolean = { false },
) {
    val focus = remember(tabs) { tabs.associateWith { FocusRequester() } }
    Row(
        // A narrow folio scrolls its ribbons rather than breaking a name, with room inside for a focus ring.
        modifier.horizontalScroll(rememberScrollState()).padding(Sizes.ringGap + Sizes.ring).selectableGroup().onPreviewKeyEvent { event ->
            val step = stepOf(event)
            if (step != 0) {
                val next = tabs[(tabs.indexOf(open) + step).mod(tabs.size)]
                onOpen(next)
                focus.getValue(next).requestFocus()
            }
            step != 0
        },
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
    ) {
        tabs.forEach { tab ->
            val isOpen = tab == open
            Ribbon(
                label(tab),
                description(tab),
                isOpen,
                marked(tab),
                Modifier.focusRequester(focus.getValue(tab)).then(if (isOpen && opened != null) Modifier.focusRequester(opened) else Modifier),
            ) { onOpen(tab) }
        }
    }
}

/** How far [event] moves along the ribbons: one on, one back, or none where it is not a key of theirs. */
private fun stepOf(event: KeyEvent): Int = when {
    event.type != KeyEventType.KeyDown -> 0
    event.key == Key.DirectionRight -> 1
    event.key == Key.DirectionLeft -> -1
    event.key == Key.Tab && event.isCtrlPressed -> if (event.isShiftPressed) -1 else 1
    else -> 0
}

/** One ribbon, a fingertip tall above its swallowtail, read out as [description]. */
@Composable
private fun Ribbon(label: String, description: String, open: Boolean, marked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val scheme = Palette
    val small = LocalSmallRibbons.current
    Box(
        modifier
            .focusRing(focused, Swallowtail, scheme.focus)
            .heightIn(min = Sizes.fingertip + TAIL)
            .widthIn(min = Sizes.fingertip)
            .background(if (open) scheme.fill else scheme.band, Swallowtail)
            .selectable(open, presses, null, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(start = if (small) Sizes.near else Sizes.margin, end = if (small) Sizes.near else Sizes.margin, bottom = TAIL),
        contentAlignment = Alignment.Center,
    ) {
        val type = MaterialTheme.typography.titleMedium
        val ink = if (open) scheme.accentInk else scheme.accent
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MARK / 2)) {
            Text(label, maxLines = 1, softWrap = false, style = if (small) type.copy(fontSize = SMALL_TYPE) else type, color = ink)
            if (marked) Box(Modifier.size(MARK).background(ink, CircleShape).testTag(RIBBON_MARK))
        }
    }
}

/** A ribbon's cut: its foot notched up into a swallowtail. */
private val Swallowtail = GenericShape { size, _ ->
    val notch = size.height * TAIL.value / (Sizes.fingertip + TAIL).value
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(size.width / 2, size.height - notch)
    lineTo(0f, size.height)
    close()
}

/**
 * Whether ribbons are drawn small, closer round their words and in smaller type, as on a phone's narrow sheet, so a
 * party of four keeps every name in view.
 */
val LocalSmallRibbons = staticCompositionLocalOf { false }

/** The dot a marked ribbon wears after its words. */
private val MARK = 6.dp

/** The test tag of a marked ribbon's dot. */
const val RIBBON_MARK = "ribbon-mark"

/** A small ribbon's type. */
private val SMALL_TYPE = 17.sp

/** How far a ribbon's swallowtail hangs below its words. */
private val TAIL = 10.dp
