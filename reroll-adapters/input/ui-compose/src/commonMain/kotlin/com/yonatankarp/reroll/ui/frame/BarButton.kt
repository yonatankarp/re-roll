package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing
import kotlinx.coroutines.delay

/** The word a bar button draws beside or under its glyph, on the word itself, for tests to find: screen readers hear the button's [description]. */
internal val BarWords = SemanticsPropertyKey<String>("BarWords")

private var SemanticsPropertyReceiver.barWords by BarWords

/**
 * A button of the bar: a pill sunk into the leather with its [glyph] and its [label], set beside or under the glyph or
 * left out as the bar's room allows ([words]), the word clear of the pill's ring and faded with its glyph; at least a
 * fingertip either way, read out as [description], and gilt while what it opens is [open]. One not [enabled] is
 * faded, read out as unavailable and does nothing, but keeps its place and the keyboard's focus; one with nothing to
 * offer now ([unoffered], read out after its name) is faded as if it were, and still pressed, to say why.
 */
@Composable
fun BarButton(
    glyph: Glyph,
    label: String,
    words: WordPlace,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = label,
    open: Boolean = false,
    enabled: Boolean = true,
    unoffered: String? = null,
    command: FrameShortcut? = null,
) {
    val key = command?.takeIf { enabled && unoffered == null }?.let { LocalKeyNames.current?.command(it.letter) }
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val hovered by presses.collectIsHoveredAsState()
    // A fingertip held on a glyph whose word gave way shows its name a while, as the pointer would.
    var held by remember { mutableStateOf(false) }
    if (held) {
        LaunchedEffect(Unit) {
            delay(HELD_MILLIS)
            held = false
        }
    }
    val scheme = Palette
    val disc = when {
        open -> scheme.gold
        (pressed || focused) && enabled -> scheme.leather
        else -> scheme.leatherDeep
    }
    val faded = if (enabled && unoffered == null) 1f else FADED
    val ink = (if (open) scheme.leather else scheme.leatherInk).copy(alpha = faded)
    Box(
        modifier.focusRing(focused, CircleShape, scheme.focusDark)
            .sizeIn(minWidth = Sizes.fingertip, minHeight = Sizes.fingertip)
            .background(disc, CircleShape)
            .border(Sizes.line, if (focused) scheme.gold else scheme.leatherRing, CircleShape)
            .hoverable(presses)
            .combinedClickable(presses, indication = null, onLongClick = if (words == WordPlace.None) ({ held = true }) else null) { if (enabled) onClick() }
            // The button is read out as one, by its description; its word adds nothing a screen reader hears.
            .semantics(mergeDescendants = true) {
                this[SemanticsProperties.ContentDescription] = listOfNotNull(description, key)
                role = Role.Button
                (if (open) OPEN else unoffered)?.let { stateDescription = it }
                if (!enabled) disabled()
                onClick {
                    if (enabled) onClick()
                    enabled
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // With its word given way the glyph is the short form ("Text must fit"), and its name is shown as a key's is:
        // under the pointer, while it has the keyboard, or held under a fingertip.
        val tip = key?.let { "$description ($it)" } ?: description.takeIf { words == WordPlace.None }
        tip?.let { KeyTip(it, hovered || focused || held) }
        val icon = @Composable { Icon(glyph.vector, null, Modifier.size(Sizes.icon), tint = ink) }
        val word = @Composable {
            Text(label, Modifier.clearAndSetSemantics { barWords = label }, color = ink, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
        }
        when (words) {
            WordPlace.Beside -> Row(Modifier.padding(horizontal = Sizes.margin), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                icon()
                word()
            }
            WordPlace.Under -> Column(Modifier.padding(horizontal = Sizes.margin, vertical = Sizes.near), horizontalAlignment = Alignment.CenterHorizontally) {
                icon()
                word()
            }
            WordPlace.None -> icon()
        }
    }
}

/** What a bar button whose drawer or menu is open says of it. */
internal const val OPEN = "Open"

private const val FADED = 0.5f

/** How long a name held under a fingertip stays shown. */
private const val HELD_MILLIS = 1500L
