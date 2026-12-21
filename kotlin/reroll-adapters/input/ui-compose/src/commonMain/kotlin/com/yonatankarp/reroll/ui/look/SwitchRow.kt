package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * A row that is a switch, the whole of it pressed to turn it [on] or off ([onChange]), at least a choice's height: its
 * [glyph] and [label] on the leading side, the switch on the trailing one, its track in the accent while on with a check
 * on its knob, so the state is not told by colour alone, and the track of what is off while off. Read out as a switch,
 * on or off, by its label. With the keyboard's focus it wears the ring.
 */
@Composable
fun SwitchRow(label: String, on: Boolean, glyph: Glyph, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val scheme = Palette
    Row(
        modifier.fillMaxWidth().heightIn(min = Sizes.choice)
            .focusRing(focused, MaterialTheme.shapes.small, scheme.focus)
            .toggleable(on, presses, indication = null, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(glyph.vector, null, Modifier.size(Sizes.icon), tint = scheme.accent)
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Box(
            Modifier.size(TRACK_WIDTH, TRACK_HEIGHT).background(if (on) scheme.accent else scheme.trackOff, CircleShape).padding(KNOB_GAP),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(KNOB).background(scheme.panel, CircleShape), contentAlignment = Alignment.Center) {
                if (on) Icon(Glyph.Check.vector, null, Modifier.size(KNOB_GLYPH).testTag(KNOB_CHECK), tint = scheme.accent)
            }
        }
    }
}

/** What the check on a switch's knob is found by. */
internal const val KNOB_CHECK = "knob check"

/** The switch's track, across and tall. */
private val TRACK_WIDTH = 52.dp
private val TRACK_HEIGHT = 32.dp

/** The knob, and its check. */
private val KNOB = 26.dp
private val KNOB_GLYPH = 16.dp

/** The track showing round the knob. */
private val KNOB_GAP = 3.dp
