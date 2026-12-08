package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * Where the making stands among its [steps], along the top and wrapping onto more lines where they do not fit: the
 * current step in the headings' red over a red rule, every other a button that goes to it when it has an answer
 * ([onPick]), a step done marked with a tick. Each is read out with how far along it is.
 */
@Composable
internal fun StepsAlong(steps: List<Creation.Step>, onPick: (Option.Id) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        steps.forEach { step ->
            val label = when (step.status) {
                Creation.Step.Status.Done -> "✓ ${step.title}"
                Creation.Step.Status.Current, Creation.Step.Status.Todo -> step.title
            }
            val state = Modifier.semantics(mergeDescendants = true) { stateDescription = step.status.said }
            val answer = step.answer
            when {
                step.status == Creation.Step.Status.Current || answer == null -> Box(state.heightIn(min = Sizes.fingertip), contentAlignment = Alignment.Center) {
                    Column(Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, Modifier.padding(horizontal = Sizes.near), style = MaterialTheme.typography.labelLarge, color = step.status.ink)
                        if (step.status == Creation.Step.Status.Current) HorizontalDivider(thickness = Sizes.rule, color = Palette.accent)
                    }
                }
                else -> BookButton(label, { onPick(answer) }, state, description = step.title)
            }
        }
    }
}

/** How a step's place is read out. */
private val Creation.Step.Status.said: String
    get() = when (this) {
        Creation.Step.Status.Done -> DONE
        Creation.Step.Status.Current -> CURRENT
        Creation.Step.Status.Todo -> TO_DO
    }

/** The colour a step's title is written in when it is not a button. */
private val Creation.Step.Status.ink
    @Composable get() = when (this) {
        Creation.Step.Status.Current -> Palette.accent
        Creation.Step.Status.Done, Creation.Step.Status.Todo -> Palette.ink
    }

/** How a step done is read out. */
internal const val DONE = "Done"

/** How the step the making stands at is read out. */
internal const val CURRENT = "Current step"

/** How a step still to come is read out. */
internal const val TO_DO = "To do"
