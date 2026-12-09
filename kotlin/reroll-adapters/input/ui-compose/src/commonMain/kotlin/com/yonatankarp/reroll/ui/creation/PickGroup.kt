package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A group of picks on one page: its title and the word under it, then its picks as cards, or as chips, smaller and more
 * to a row. A folded group shows only a button with its title, which unfolds it and folds it again; it starts unfolded
 * when the character has one of its picks. Whether it is unfolded is the group's own, like a scroll. Pressing a pick
 * gives its answer ([onPick]), but a chip the character has already is not given again; a pick's details open by
 * [onDetails].
 */
@Composable
internal fun PickGroup(group: Creation.Group, width: WidthClass, onPick: (Creation.Choice) -> Unit, onDetails: (Creation.Choice) -> Unit) {
    var unfolded by rememberSaveable(group.title) { mutableStateOf(group.choices.any { it.selected }) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        if (group.folded) {
            BookButton(group.title, { unfolded = !unfolded }, Modifier.semantics { stateDescription = if (unfolded) SHOWN else HIDDEN })
        } else {
            Text(group.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.labelMedium, color = Palette.accent)
        }
        if (!group.folded || unfolded) {
            group.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            val columns = when (group.layout) {
                Creation.Group.Layout.Cards -> width.cardColumns
                Creation.Group.Layout.Chips -> width.chipColumns
            }
            Grid(group.choices, columns) { choice, room ->
                val pick = when (group.layout) {
                    Creation.Group.Layout.Cards -> { -> onPick(choice) }
                    Creation.Group.Layout.Chips -> { -> if (!choice.selected) onPick(choice) }
                }
                PickCard(choice, pick, { onDetails(choice) }, room)
            }
        }
    }
}

/** How many cards stand side by side at this width. */
internal val WidthClass.cardColumns: Int
    get() = when (this) {
        WidthClass.Phone -> 1
        WidthClass.Tablet, WidthClass.Desktop -> 2
    }

/** How many chips stand side by side at this width, more than cards, as each says less. */
internal val WidthClass.chipColumns: Int
    get() = when (this) {
        WidthClass.Phone, WidthClass.Desktop -> 2
        WidthClass.Tablet -> 3
    }

/** What a folded group's button says of its picks while they are unfolded. */
internal const val SHOWN = "Shown"

/** What a folded group's button says of its picks while they are folded away. */
internal const val HIDDEN = "Hidden"
