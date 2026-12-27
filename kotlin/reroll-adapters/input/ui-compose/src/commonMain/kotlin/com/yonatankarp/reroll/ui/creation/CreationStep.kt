package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A step of making a character, drawn in place of the choices: its ways in, as [making] says the player is looking at
 * them, while it has any; else the hero as it stands, folded above the step on one page (on a desktop it has a page of
 * its own), the step's heading with Undo beside it, unavailable where the last step cannot be taken back
 * ([undoable]), the words under it, the hero's name to type, its picks as tiles, its groups of picks with the
 * steppers after the first, the character so far, what was chosen, each a row that goes back to change it, and the way
 * on, unless the pick chosen carries it under its row. The tiles carry the seals of the keys that pick them, as
 * [Creation.keyed] numbers them. Every press that answers gives the answer it shows ([onPick]); a name typed is given
 * by [onName], with the answer to give after it, if any, each change to it, [typed] after, sent by [onType]; looking among the ways in goes to [onLook], a pick's details
 * open by [onDetails] and Undo takes back the last step ([onUndo]). The pictures of the hero and of its picks, such as a
 * ready hero's portrait, are drawn from [pictures], where they are read.
 */
@Composable
fun CreationStep(
    creation: Creation,
    making: Making,
    width: WidthClass,
    undoable: Boolean,
    typed: String?,
    onPick: (Option.Id) -> Unit,
    onName: (String, Option.Id?) -> Unit,
    onType: (String) -> Unit,
    onLook: (Making) -> Unit,
    onDetails: (Creation.Choice) -> Unit,
    onUndo: () -> Unit,
    pictures: Map<PicturePath, ImageBitmap> = emptyMap(),
) {
    val keys = creation.keyed(making)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        if (creation.doors.isNotEmpty()) {
            WaysIn(creation.heading, creation.doors, making, keys, width, onPick, onLook, onDetails, pictures)
            return@Column
        }
        creation.hero?.let { hero ->
            when (width) {
                WidthClass.Desktop -> Unit
                WidthClass.Tablet, WidthClass.Phone -> HeroCard(hero, foldable = true, picture = hero.picture?.let(pictures::get))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Heading(creation.heading, Modifier.weight(1f))
            BookButton(UNDO, onUndo, look = ButtonLook.Quiet, enabled = undoable, description = UNDO_SAID, glyph = Glyph.Undo, command = FrameShortcut.Undo)
        }
        creation.intro?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        // A name typed and not yet given is given before the way on, so pressing it never loses the name.
        val name = creation.name
        val shown = typed ?: name?.value.orEmpty()
        val onward: (Option.Id) -> Unit = { next -> if (name != null) onName(shown, next) else onPick(next) }
        name?.let { NameField(it, shown, onType) { onName(shown, null) } }
        if (creation.choices.isNotEmpty()) {
            Grid(creation.choices, width.cardColumns) { choice, room ->
                PickCard(choice, { onPick(choice.option) }, { onDetails(choice) }, room, toggles = false, number = keys.numberOf(choice.option))
            }
        }
        // The steppers, such as the scores, follow the first group, such as how they are set.
        creation.groups.take(1).forEach { PickGroup(it, width, keys, creation.next, onPick, onDetails, pictures) }
        creation.steppers?.let { StepperRows(it, onPick) }
        creation.groups.drop(1).forEach { PickGroup(it, width, keys, creation.next, onPick, onDetails, pictures) }
        creation.summary.forEach { Entry(it.label, it.value) }
        creation.review.forEach { row -> Entry(row.label, row.value, row.change?.let { change -> { onPick(change) } }) }
        if (creation.review.isNotEmpty() || creation.summary.isNotEmpty()) HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        // The way on is carried under the pick chosen where it is opened there.
        creation.next?.takeUnless { creation.groups.any { it.opened != null } }?.let { next ->
            Row(Modifier.fillMaxWidth().padding(top = Sizes.near), horizontalArrangement = Arrangement.End) {
                BookButton(next.label, { onward(next.answer) }, look = ButtonLook.Primary)
            }
        }
    }
}

/**
 * A thing chosen, or a figure of the character so far, on a hairline: its [label] in bold sans beside its
 * [value]; one that can be changed ([onChange]) is a row to press, with a chevron, read out as changing it.
 */
@Composable
private fun Entry(label: String, value: String, onChange: (() -> Unit)? = null) {
    Column {
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        val pressed = onChange?.let { change ->
            Modifier.clickable(onClick = change).clearAndSetSemantics {
                contentDescription = "$CHANGE $label, $value"
                role = Role.Button
                onClick {
                    change()
                    true
                }
            }
        } ?: Modifier
        Row(
            Modifier.fillMaxWidth().heightIn(min = Sizes.fingertip).then(pressed).padding(vertical = Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.margin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(LABEL_SHARE), style = MaterialTheme.typography.titleSmall)
            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (onChange != null) Icon(Glyph.Onward.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink)
        }
    }
}

/** How much of a line's width its label takes against its value's. */
private const val LABEL_SHARE = 0.4f

/** How a row of a thing chosen is read out, before its label: pressing it goes back to change it. */
internal const val CHANGE = "Change"

/** The button beside the step's heading that takes back the last step, and how it is read out. */
internal const val UNDO = "Undo"
internal const val UNDO_SAID = "Undo the last choice"
