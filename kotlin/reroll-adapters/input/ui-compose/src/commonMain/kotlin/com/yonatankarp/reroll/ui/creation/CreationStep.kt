package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * A step of making a character, drawn in place of the choices: its ways in, as [making] says the player is looking at
 * them, while it has any; else the steps along the top, the hero as it stands, folded above the step on one page (on a
 * desktop it has a page of its own), the step's heading and the words under it, its picks as cards, its groups of picks
 * with the steppers after the first, the character so far, what was chosen with a Change beside each, and the way on.
 * Every press that answers gives the answer it shows ([onPick]); looking among the ways in goes to [onLook] and a
 * pick's details open by [onDetails].
 */
@Composable
fun CreationStep(
    creation: Creation,
    making: Making,
    width: WidthClass,
    onPick: (Option.Id) -> Unit,
    onLook: (Making) -> Unit,
    onDetails: (Creation.Choice) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        if (creation.doors.isNotEmpty()) {
            WaysIn(creation.heading, creation.doors, making, width, onPick, onLook, onDetails)
            return@Column
        }
        if (creation.steps.isNotEmpty()) StepsAlong(creation.steps, onPick)
        creation.hero?.let { hero ->
            when (width) {
                WidthClass.Desktop -> Unit
                WidthClass.Tablet, WidthClass.Phone -> HeroCard(hero, foldable = true)
            }
        }
        Subheading(creation.heading)
        creation.intro?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        if (creation.choices.isNotEmpty()) {
            Grid(creation.choices, width.cardColumns) { choice, room ->
                PickCard(choice, { onPick(choice.option) }, { onDetails(choice) }, room, toggles = false)
            }
        }
        // The steppers, such as the scores, follow the first group, such as how they are set.
        creation.groups.take(1).forEach { PickGroup(it, width, { choice -> onPick(choice.option) }, onDetails) }
        creation.steppers?.let { StepperRows(it, onPick) }
        creation.groups.drop(1).forEach { PickGroup(it, width, { choice -> onPick(choice.option) }, onDetails) }
        creation.summary.forEach { Entry(it.label, it.value) }
        creation.review.forEach { row -> Entry(row.label, row.value) { row.change?.let { ChangeButton(row.label) { onPick(it) } } } }
        creation.next?.let { BookButton(it.label, { onPick(it.answer) }, Modifier.fillMaxWidth(), look = ButtonLook.Filled) }
    }
}

/** A thing chosen, or a figure of the character so far: its [label] beside its [value], and what [after] it, if any. */
@Composable
private fun Entry(label: String, value: String, after: @Composable () -> Unit = {}) {
    Column {
        HorizontalDivider(thickness = Sizes.line, color = Palette.gold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(LABEL_SHARE), style = MaterialTheme.typography.labelMedium)
            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            after()
        }
    }
}

/** The button beside a thing chosen that goes back to change it, read out with what it changes. */
@Composable
private fun ChangeButton(label: String, onClick: () -> Unit) {
    BookButton(CHANGE, onClick, description = "$CHANGE $label")
}

/** How much of a line's width its label takes against its value's. */
private const val LABEL_SHARE = 0.4f

/** The button beside a thing chosen that goes back to change it. */
internal const val CHANGE = "Change"
