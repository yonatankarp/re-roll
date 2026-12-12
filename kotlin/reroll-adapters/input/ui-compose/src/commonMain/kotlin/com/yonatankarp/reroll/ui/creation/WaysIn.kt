package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The ways in to making a character, as [making] says the player is looking at them, each tile with the seal of its
 * key as [keys] numbers it: every way in under the step's [heading], one under another, a door that answers at once
 * giving its answer ([onPick]) and any other opening ([onLook]); a door opened, its picks as tiles, or the question it
 * asks with its answers as tiles, the answer chosen struck in gold and the heroes it leads to under it, the one that
 * suits it best starred. The bar's Back goes back to every way in. A pick gives its answer, and its details open by
 * [onDetails].
 */
@Composable
internal fun WaysIn(
    heading: String,
    doors: List<Creation.Door>,
    making: Making,
    keys: List<Keyed>,
    width: WidthClass,
    onPick: (Option.Id) -> Unit,
    onLook: (Making) -> Unit,
    onDetails: (Creation.Choice) -> Unit,
) {
    val picks: @Composable (List<Creation.Choice>, Int) -> Unit = { choices, columns ->
        Grid(choices, columns) { choice, room ->
            PickCard(choice, { onPick(choice.option) }, { onDetails(choice) }, room, toggles = false, number = keys.numberOf(choice.option))
        }
    }
    when (making) {
        Making.AllWaysIn -> {
            Heading(heading)
            Grid(doors, 1) { door, room ->
                val through = Making.Through(door)
                val answer = door.answer
                Way(door.label, door.summary, answer?.let { { onPick(it) } } ?: { onLook(through) }, room, null, answer?.let(keys::numberOf) ?: keys.numberOf(through))
            }
        }
        is Making.Through -> when (val question = making.door.question) {
            null -> {
                Heading(making.door.label)
                picks(making.door.choices, width.cardColumns)
            }
            else -> Question(making.door, question, null, keys, width, onLook)
        }
        is Making.ByAnswer -> {
            making.door.question?.let { Question(making.door, it, making.answer, keys, width, onLook) }
            GroupHead("${making.answer.label}$FOR_YOU")
            picks(making.answer.choices, 1)
        }
    }
}

/** The question asked behind [door], its prompt over its answers as tiles, the one [chosen] struck in gold. */
@Composable
private fun Question(
    door: Creation.Door,
    question: Creation.Question,
    chosen: Creation.Question.Answer?,
    keys: List<Keyed>,
    width: WidthClass,
    onLook: (Making) -> Unit,
) {
    Heading(question.prompt)
    Grid(question.answers, width.tileColumns) { answer, room ->
        val looking = Making.ByAnswer(door, answer)
        Way(answer.label, answer.summary, { onLook(looking) }, room, answer == chosen, keys.numberOf(looking))
    }
}

/**
 * A way in, or an answer to a door's question, as a tile to press: its [label] over its [summary], with the seal of its
 * [number] key where it has one; where it can be [chosen], read out as one option among others and struck in gold once
 * it is.
 */
@Composable
private fun Way(label: String, summary: String, onClick: () -> Unit, modifier: Modifier, chosen: Boolean?, number: Int?) {
    val struck = if (chosen == true) Palette.foil else Color.Unspecified
    BookCard(onClick, modifier, chosen = chosen, number = number) {
        Column(
            Modifier.padding(start = Sizes.margin, top = Sizes.apart, end = Sizes.wide + Sizes.apart, bottom = Sizes.apart),
            verticalArrangement = Arrangement.spacedBy(Sizes.capGap),
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = struck)
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = struck)
        }
    }
}

/** What follows an answer's label over the heroes it leads to. */
internal const val FOR_YOU = ": heroes for you"
