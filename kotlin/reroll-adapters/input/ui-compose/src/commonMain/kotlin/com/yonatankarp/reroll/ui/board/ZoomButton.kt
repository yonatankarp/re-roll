package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * A round button a fingertip across in the board's corner, showing [mark] and read out as [description], doing [onPress]
 * while [enabled]; faded, and doing nothing, while not.
 */
@Composable
fun ZoomButton(mark: String, description: String, enabled: Boolean, onPress: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    Box(
        Modifier.size(Sizes.fingertip).focusRing(focused, CircleShape, Palette.focus)
            .alpha(if (enabled) 1f else Battle.UNOFFERED)
            .background(Palette.vellum, CircleShape).border(Sizes.line, Palette.edge, CircleShape)
            .clickable(presses, null, enabled, role = Role.Button, onClick = onPress)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (!enabled) disabled()
                onClick {
                    if (enabled) onPress()
                    enabled
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(mark, style = MaterialTheme.typography.titleMedium, color = Palette.ink)
    }
}
