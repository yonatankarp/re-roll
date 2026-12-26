package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.movedByArrows
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * A group of picks on one page: its title in bold sans and the word under it, then its picks: as tiles bearing
 * only their names, the one the character has opened under its row ([DetailsInsert]) with the step's way on ([next]);
 * as chips, each with its line, with a Details button under one with more to it; or as one control of a few segments.
 * A tile's seal is its key's, as [keys] numbers it. A folded group shows only a button with its title, which unfolds it
 * and folds it again; it starts unfolded when the character has one of its picks. Whether it is unfolded is the
 * group's own, like a scroll. Pressing a pick gives its answer ([onPick]), but a chip the character has already is not
 * given again; a pick's details open by [onDetails]. A pick with a picture read in [pictures] shows it on its tile.
 */
@Composable
internal fun PickGroup(
    group: Creation.Group,
    width: WidthClass,
    keys: List<Keyed>,
    next: Creation.Next?,
    onPick: (Option.Id) -> Unit,
    onDetails: (Creation.Choice) -> Unit,
    pictures: Map<PicturePath, ImageBitmap> = emptyMap(),
) {
    var unfolded by rememberSaveable(group.title) { mutableStateOf(group.choices.any { it.selected }) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        if (group.folded) {
            BookButton(group.title, { unfolded = !unfolded }, Modifier.semantics { stateDescription = if (unfolded) SHOWN else HIDDEN })
        } else {
            GroupHead(group.title)
        }
        if (!group.folded || unfolded) {
            group.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            when (group.layout) {
                Creation.Group.Layout.Segmented -> Segments(group, onPick)
                Creation.Group.Layout.Cards -> {
                    val opened = group.opened
                    Grid(
                        group.choices, width.tileColumns,
                        inserted = { it == opened },
                        insert = { column -> opened?.let { DetailsInsert(it, column, width.tileColumns, width, next) { next?.let { onPick(it.answer) } } } },
                    ) { choice, room ->
                        PickCard(choice, { onPick(choice.option) }, null, room, number = keys.numberOf(choice.option), bare = true, portrait = choice.picture?.let(pictures::get))
                    }
                }
                Creation.Group.Layout.Chips -> Grid(group.choices, width.tileColumns) { choice, room ->
                    PickCard(choice, { if (!choice.selected) onPick(choice.option) }, { onDetails(choice) }, room, number = keys.numberOf(choice.option), portrait = choice.picture?.let(pictures::get))
                }
            }
        }
    }
}

/** A group's head, in bold sans. */
@Composable
internal fun GroupHead(title: String) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.labelMedium)
}

/**
 * A few ways of doing the step as one control, a pill of segments, the one the character has filled in ink; each
 * is read out as a radio button and gives its answer pressed ([onPick]), the one chosen giving nothing.
 */
@Composable
private fun Segments(group: Creation.Group, onPick: (Option.Id) -> Unit) {
    val pill = CircleShape
    Row(
        Modifier.fillMaxWidth().clip(pill).border(Sizes.control, Palette.edge, pill).selectableGroup()
            .semantics { contentDescription = group.title }.movedByArrows(),
    ) {
        group.choices.forEach { choice ->
            val presses = remember { MutableInteractionSource() }
            val focused by presses.collectIsFocusedAsState()
            Box(
                Modifier.weight(1f).heightIn(min = Sizes.fingertip).focusRing(focused, pill, Palette.focus)
                    .background(if (choice.selected) Palette.ink else Color.Transparent, pill)
                    .selectable(choice.selected, presses, null, role = Role.RadioButton) { if (!choice.selected) onPick(choice.option) }
                    .padding(horizontal = Sizes.margin),
                contentAlignment = Alignment.Center,
            ) {
                Text(choice.label, style = MaterialTheme.typography.labelLarge, color = if (choice.selected) Palette.parchment else Palette.ink)
            }
        }
    }
}

/** The pick of a group of tiles the character has, opened under its row, where there is more to say of it. */
internal val Creation.Group.opened: Creation.Choice?
    get() = choices.firstOrNull { it.selected && (it.summary != null || it.detail != null) }.takeIf { layout == Creation.Group.Layout.Cards }

/** How many tiles of a step's picks stand side by side at this width. */
internal val WidthClass.tileColumns: Int
    get() = when (this) {
        WidthClass.Phone -> 2
        WidthClass.Tablet, WidthClass.Desktop -> 3
    }

/** How many cards with a line or two stand side by side at this width, as heroes or a level's picks. */
internal val WidthClass.cardColumns: Int
    get() = when (this) {
        WidthClass.Phone -> 1
        WidthClass.Tablet, WidthClass.Desktop -> 2
    }

/** What a folded group's button says of its picks while they are unfolded. */
internal const val SHOWN = "Shown"

/** What a folded group's button says of its picks while they are folded away. */
internal const val HIDDEN = "Hidden"
