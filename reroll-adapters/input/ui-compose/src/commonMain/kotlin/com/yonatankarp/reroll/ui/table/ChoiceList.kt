package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.LocalOddsInWords
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.LineToPress
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Seal
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * The choices of the decision waited on, each group under its heading where it has one, numbered across the groups
 * in the order drawn, each a flat line of the page with the seal of the number key that picks it, where there is one. A
 * group's heading carries its note, as "Level 1 spells · 2 slots". A choice shows its small print under its label, and says so when it ends the adventure ([endsEarly]). Pressing one
 * sends it up ([onChoose]).
 */
@Composable
fun ChoiceList(
    groups: List<ChoiceGroup>,
    endsEarly: Set<Option.Id>,
    onChoose: (ChoiceGroup.Choice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = groups.flatMap { it.choices }.withIndex().associate { (place, choice) -> choice to place + 1 }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        groups.forEach { group ->
            listOfNotNull(group.title, group.note).takeIf { it.isNotEmpty() }?.let { Subheading(it.joinToString(" · ")) }
            group.choices.forEach { choice ->
                Choice(numbers.getValue(choice), choice, choice.option in endsEarly) { onChoose(choice) }
            }
        }
    }
}

/**
 * One [choice], a flat line of the page to press: a story's choice, a fight's action, a spell or a reaction alike. It
 * shows the choice's words as the view gives them, its label and its small print, and the seal of the [number] key that
 * picks it where there is one and keys are named; a phone, naming none, gives the words the seal's room. A fight action
 * with figures shows them as columns instead: its name, and its aim after it in quieter type where the rule system gives
 * one, its reach · effect under it, with its odds in words after them where the system tells them and the player keeps
 * them written ([LocalOddsInWords]), and its seal and its own bonus or DC on the name's line, the odds at the trailing edge,
 * written out ([written]). Its detail then shows only while the row is hovered or focused, or while its own disclosure,
 * a fingertip's target beside the row's press and apart from it, is opened; opening it chooses nothing. Every figured
 * row keeps the disclosure's room, so the odds line up whether a row has a detail or not.
 */
@Composable
internal fun Choice(number: Int?, choice: ChoiceGroup.Choice, ends: Boolean, onClick: () -> Unit) {
    val band = choice.band?.takeIf { LocalOddsInWords.current }?.let(::said)
    val figures = choice.figures ?: return Line(number, choice, band, ends, onClick)
    val detail = choice.detail
    val presses = remember { MutableInteractionSource() }
    val hovered by presses.collectIsHoveredAsState()
    val focused by presses.collectIsFocusedAsState()
    // Keyed by the option, so an opened detail never stays open for another action drawn in the same place.
    var opened by remember(choice.option) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        val row = Modifier.weight(1f).testTag(CHOICE_ROW).semantics { contentDescription = spoken(choice.label, figures, band) }
        LineToPress(onClick, row, presses) {
            Row(
                Modifier.heightIn(min = Sizes.choice).padding(start = Sizes.near, top = Sizes.near, end = Sizes.near, bottom = Sizes.near),
                horizontalArrangement = Arrangement.spacedBy(Sizes.margin),
                verticalAlignment = Alignment.Top,
            ) {
                // The seal tops the row and the odds share the name's baseline, however tall an opened detail makes the row.
                Seal(number)
                Column(Modifier.weight(1f).alignByBaseline(), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                    Text(named(figures), style = MaterialTheme.typography.bodyLarge)
                    listOfNotNull(figures.reach, figures.effect, band).takeIf { it.isNotEmpty() }
                        ?.let { Text(it.joinToString(" · "), style = MaterialTheme.typography.bodyMedium) }
                    if (detail != null && (opened || hovered || focused)) {
                        Text(detail, Modifier.testTag(CHOICE_DETAIL), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (ends) Text(ENDS_HERE, style = MaterialTheme.typography.bodyMedium, color = Palette.danger)
                }
                figures.odds?.let { Text(written(it), Modifier.alignByBaseline(), style = MaterialTheme.typography.titleMedium) }
            }
        }
        // The disclosure's cell carries on the row's hairline under it; the disclosure stays by the name however tall the detail makes the row.
        Column(Modifier.width(Sizes.fingertip).fillMaxHeight()) {
            Box(Modifier.weight(1f).padding(top = Sizes.near / 2), contentAlignment = Alignment.TopCenter) {
                if (detail != null) Disclosure(figures.name, opened) { opened = !opened }
            }
            HorizontalDivider(thickness = Sizes.line, color = Palette.cardEdge)
        }
    }
}

/**
 * A row without figures: its label, its [band] in words under it where it has one, and its small print as the view gives
 * them, after its key's seal where keys are named.
 */
@Composable
private fun Line(number: Int?, choice: ChoiceGroup.Choice, band: String?, ends: Boolean, onClick: () -> Unit) {
    LineToPress(onClick, Modifier.fillMaxWidth().testTag(CHOICE_ROW)) {
        Row(
            Modifier.heightIn(min = Sizes.choice).padding(start = Sizes.near, top = Sizes.near, end = Sizes.near, bottom = Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.margin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Seal(number)
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                Text(choice.label, style = MaterialTheme.typography.bodyLarge)
                band?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                choice.detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                if (ends) Text(ENDS_HERE, style = MaterialTheme.typography.bodyMedium, color = Palette.danger)
            }
        }
    }
}

/** The disclosure of the detail of the row of the action [name]: a fingertip's target, read out as shown or hidden. */
@Composable
private fun Disclosure(name: String, opened: Boolean, onToggle: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    Box(
        Modifier.size(Sizes.fingertip)
            .clickable(presses, indication = null, role = Role.Button, onClick = onToggle)
            .semantics {
                contentDescription = "$MORE_ABOUT $name"
                stateDescription = if (opened) DETAIL_SHOWN else DETAIL_HIDDEN
            },
        contentAlignment = Alignment.Center,
    ) {
        // The ring is drawn inside the fingertip's target, so no panel's or sheet's edge cuts it.
        Box(Modifier.matchParentSize().padding(Sizes.ringGap + Sizes.ring).focusRing(focused, CircleShape, Palette.focus))
        Icon((if (opened) Glyph.Unfold else Glyph.Onward).vector, null, Modifier.size(Sizes.icon))
    }
}

/** A fight row's name, then its aim, where the rule system gives one, in quieter type, wrapping after the name if need be. */
@Composable
private fun named(figures: ChoiceGroup.Choice.Figures): AnnotatedString = buildAnnotatedString {
    append(figures.name)
    figures.aim?.let { aim ->
        append(" ")
        withStyle(MaterialTheme.typography.bodyMedium.toSpanStyle()) { append(aim) }
    }
}

/** How [odds] reads on a row: a bonus with its sign, "+4" or "−1", a save as "DC 13 Dex". */
internal fun written(odds: ChoiceGroup.Choice.Odds): String = when (odds) {
    is ChoiceGroup.Choice.Odds.Bonus -> if (odds.value < 0) "\u2212${-odds.value}" else "+${odds.value}"
    is ChoiceGroup.Choice.Odds.Save -> "DC ${odds.dc} ${odds.ability}"
}

/** What a screen reader reads for a fight row: its full [label], then its figures, then its [band] in words. */
private fun spoken(label: String, figures: ChoiceGroup.Choice.Figures, band: String?): String =
    listOfNotNull(label, figures.reach, figures.effect, figures.odds?.let(::written), band).joinToString(", ")

/** How a [band] of odds is said: "likely", "even odds" or "a long shot". */
internal fun said(band: ChoiceGroup.Choice.Band): String = when (band) {
    ChoiceGroup.Choice.Band.Likely -> "likely"
    ChoiceGroup.Choice.Band.EvenOdds -> "even odds"
    ChoiceGroup.Choice.Band.LongShot -> "a long shot"
}

/** The tag each choice's row is found by in tests. */
const val CHOICE_ROW = "choice row"

/** What a choice that ends the adventure early says under its label. */
const val ENDS_HERE = "Ends the adventure"

/** The tag a fight row's detail is found by in tests, while it shows. */
const val CHOICE_DETAIL = "choice detail"

/** How a fight row's disclosure is read out: what it is about, and whether its detail shows. */
const val MORE_ABOUT = "More about"
const val DETAIL_SHOWN = "Shown"
const val DETAIL_HIDDEN = "Hidden"
