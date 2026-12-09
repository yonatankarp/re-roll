package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * The ways in to making a character, as [making] says the player is looking at them: every way in under the step's
 * [heading], a door that answers at once giving its answer ([onPick]) and any other opening ([onLook]); a door opened,
 * its picks as cards, or the question it asks with its answers as cards; or the picks an answer leads to, the first
 * the one that suits it best. Away from every way in, a button goes back to them, or from an answer's picks back to its
 * question. A pick gives its answer, and its details open by [onDetails].
 */
@Composable
internal fun WaysIn(
    heading: String,
    doors: List<Creation.Door>,
    making: Making,
    width: WidthClass,
    onPick: (Option.Id) -> Unit,
    onLook: (Making) -> Unit,
    onDetails: (Creation.Choice) -> Unit,
) {
    val picks: @Composable (List<Creation.Choice>) -> Unit = { choices ->
        Grid(choices, width.cardColumns) { choice, room -> PickCard(choice, { onPick(choice.option) }, { onDetails(choice) }, room, toggles = false) }
    }
    when (making) {
        Making.AllWaysIn -> {
            Subheading(heading)
            Grid(doors, width.doorColumns) { door, room ->
                val open = door.answer?.let { answer -> { onPick(answer) } } ?: { onLook(Making.Through(door)) }
                Way(door.label, door.summary, open, room)
            }
        }
        is Making.Through -> {
            BookButton(ALL_WAYS_IN, { onLook(Making.AllWaysIn) })
            when (val question = making.door.question) {
                null -> {
                    Subheading(making.door.label)
                    picks(making.door.choices)
                }
                else -> {
                    Subheading(question.prompt)
                    Grid(question.answers, width.cardColumns) { answer, room ->
                        Way(answer.label, answer.summary, { onLook(Making.ByAnswer(making.door, answer)) }, room)
                    }
                }
            }
        }
        is Making.ByAnswer -> {
            BookButton(ANOTHER_ANSWER, { onLook(Making.Through(making.door)) })
            Subheading("${making.answer.label}$FOR_YOU")
            Text(BEST_FIRST, style = MaterialTheme.typography.bodyMedium)
            picks(making.answer.choices)
        }
    }
}

/** A way in, or an answer to a door's question, as a card to press: its [label] over its [summary]. */
@Composable
private fun Way(label: String, summary: String, onClick: () -> Unit, modifier: Modifier) {
    BookCard(onClick, modifier) {
        Column(Modifier.padding(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.capGap)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(summary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** How many ways in stand side by side at this width. */
private val WidthClass.doorColumns: Int
    get() = when (this) {
        WidthClass.Phone -> 1
        WidthClass.Tablet, WidthClass.Desktop -> 3
    }

/** The button that goes back from a way in to every way in. */
internal const val ALL_WAYS_IN = "All the ways in"

/** The button that goes back from an answer's picks to the question. */
internal const val ANOTHER_ANSWER = "Another answer"

/** What follows an answer's label over the picks it leads to. */
internal const val FOR_YOU = ": heroes for you"

/** What is said over the picks an answer leads to. */
internal const val BEST_FIRST = "The first suits it best. Each is ready to play, and you can change anything before you begin."
