package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A pick drawn as a card: its label, the line under it and, when it is the one suggested, a Suggested badge. A pick
 * the character can have or not ([toggles]) is read out as checked while the character has it, and drawn as a chosen
 * card is, the darker parchment edged in the headings' red; any other, such as a ready hero, is a card to press. A pick
 * with more to it has a Details button under it, drawn with [details], which calls [onDetails]; pressing the card
 * calls [onPick].
 */
@Composable
internal fun PickCard(
    choice: Creation.Choice,
    onPick: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier,
    toggles: Boolean = true,
    details: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.line)) {
        val face = Modifier.fillMaxWidth().weight(1f)
        if (toggles) Toggled(choice.selected, onPick, face) { Face(choice) } else BookCard(onPick, face) { Face(choice) }
        if (choice.detail != null) BookButton(DETAILS, onDetails, details.fillMaxWidth(), description = "$DETAILS of ${choice.label}")
    }
}

@Composable
private fun Face(choice: Creation.Choice) {
    Column(Modifier.padding(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.capGap)) {
        Text(choice.label, style = MaterialTheme.typography.titleMedium)
        choice.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (choice.recommended) Suggested()
    }
}

/** The badge on the pick suggested. */
@Composable
private fun Suggested() {
    Surface(shape = MaterialTheme.shapes.small, color = Palette.panel, border = BorderStroke(Sizes.line, Palette.brass)) {
        Text(SUGGESTED, Modifier.padding(horizontal = Sizes.near), style = MaterialTheme.typography.labelMedium, color = Palette.ink)
    }
}

/** A card that is checked or not ([checked]), pressed by [onToggle], at least a fingertip tall, darkening while pressed. */
@Composable
private fun Toggled(checked: Boolean, onToggle: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val shape = MaterialTheme.shapes.medium
    Surface(
        modifier.heightIn(min = Sizes.fingertip).clip(shape).toggleable(checked, presses, null, role = Role.Checkbox) { onToggle() },
        shape = shape,
        color = if (pressed || checked) Palette.pressed else Palette.panel,
        border = when {
            focused -> BorderStroke(Sizes.ring, ButtonLook.Plain.ring)
            checked -> BorderStroke(Sizes.rule, Palette.accent)
            else -> BorderStroke(Sizes.line, Palette.edge)
        },
        shadowElevation = Sizes.cardLift,
        content = content,
    )
}

/** The button under a pick that opens what more there is to it. */
internal const val DETAILS = "Details"

/** The badge on the pick suggested. */
internal const val SUGGESTED = "Suggested"
