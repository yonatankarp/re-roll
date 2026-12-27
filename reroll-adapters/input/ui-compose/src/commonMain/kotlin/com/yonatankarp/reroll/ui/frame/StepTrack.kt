package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * Where the making of a hero stands among its [steps], in the bar between Back and Menu. On a desktop each step along
 * it in bold sans, a dash between: a step done after a gold check, the current one in the leather's ink after a
 * gold dot, one to come muted after an open ring; only a step done is a link, going back to it ([onStep]), never the
 * current one or one to come, even where it has an answer. Before any is entered, every step is muted and none is a link. On a tablet or phone, short of room, the
 * current step's title over how far along it is. Each step is read out with its title and how far along it is.
 */
@Composable
internal fun StepTrack(steps: List<Creation.Step>, width: WidthClass, onStep: (Option.Id) -> Unit, modifier: Modifier = Modifier) {
    when (width) {
        // Larger text than the bar has room for scrolls along it rather than cutting a step short.
        WidthClass.Desktop -> Box(modifier, contentAlignment = Alignment.Center) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Sizes.near),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                steps.forEachIndexed { index, step ->
                    if (index > 0) Text(DASH, style = MaterialTheme.typography.titleSmall, color = Palette.leatherMuted)
                    Step(step, onStep)
                }
            }
        }
        WidthClass.Tablet, WidthClass.Phone -> Box(modifier, contentAlignment = Alignment.Center) {
            val current = steps.indexOfFirst { it.status == Creation.Step.Status.Current }
            if (current >= 0) {
                Column(
                    Modifier.clearAndSetSemantics { contentDescription = "${steps[current].title}, $CURRENT, ${current + 1} of ${steps.size}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(steps[current].title, style = MaterialTheme.typography.titleSmall, color = Palette.leatherInk, maxLines = 1)
                    Text("Step ${current + 1} of ${steps.size}", style = MaterialTheme.typography.bodyMedium, color = Palette.leatherMuted, maxLines = 1)
                }
            }
        }
    }
}

/** One step along the bar: its mark and title, a link back to it once it is done. */
@Composable
private fun Step(step: Creation.Step, onStep: (Option.Id) -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val answer = step.answer?.takeIf { step.status == Creation.Step.Status.Done }
    val ink = when (step.status) {
        Creation.Step.Status.Done -> Palette.leatherInk
        Creation.Step.Status.Current -> Palette.leatherInk
        Creation.Step.Status.Todo -> Palette.leatherMuted
    }
    val acting = answer?.let { Modifier.clickable(presses, null) { onStep(it) } } ?: Modifier
    Row(
        Modifier.heightIn(min = Sizes.fingertip).focusRing(focused, MaterialTheme.shapes.small, Palette.focusDark).then(acting)
            .clearAndSetSemantics {
                contentDescription = step.title
                stateDescription = step.status.said
                if (answer != null) {
                    role = Role.Button
                    onClick {
                        onStep(answer)
                        true
                    }
                }
            }
            .padding(horizontal = Sizes.capGap),
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Mark(step.status)
        Text(step.title, style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 1)
    }
}

/** A step's mark: a gold check once done, a gold dot while current, an open ring while still to come. */
@Composable
private fun Mark(status: Creation.Step.Status) {
    when (status) {
        Creation.Step.Status.Done -> Icon(Glyph.Check.vector, null, Modifier.size(MARK), tint = Palette.gold)
        Creation.Step.Status.Current -> Box(Modifier.size(DOT).background(Palette.gold, CircleShape))
        Creation.Step.Status.Todo -> Box(Modifier.size(DOT).border(Sizes.line, Palette.leatherMuted, CircleShape))
    }
}

/** How a step's place is read out. */
private val Creation.Step.Status.said: String
    get() = when (this) {
        Creation.Step.Status.Done -> DONE
        Creation.Step.Status.Current -> CURRENT
        Creation.Step.Status.Todo -> TO_DO
    }

/** The mark beside a step done, and the dot or ring beside any other. */
private val MARK = Sizes.icon
private val DOT = Sizes.apart

/** What stands between two steps along the bar. */
private const val DASH = "—"

/** How a step done is read out. */
internal const val DONE = "Done"

/** How the step the making stands at is read out. */
internal const val CURRENT = "Current step"

/** How a step still to come is read out. */
internal const val TO_DO = "To do"
