package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.look.LineToPress
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Seal
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * The choices of the decision waited on, each group under its heading where it has one, numbered across the groups
 * in the order drawn, each a flat line of the page with the seal of the number key that picks it, where there is one. A
 * choice shows its small print under its label, and says so when it ends the adventure ([endsEarly]). Pressing one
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
            group.title?.let { Subheading(it) }
            group.choices.forEach { choice ->
                Choice(numbers.getValue(choice), choice, choice.option in endsEarly) { onChoose(choice) }
            }
        }
    }
}

/**
 * One [choice], a flat line of the page to press: a story's choice, a fight's action, a spell or a reaction alike. It
 * shows the choice's words as the view gives them, its label and its small print, and the seal of the [number] key that
 * picks it where there is one and keys are named; a phone, naming none, gives the words the seal's room.
 */
@Composable
internal fun Choice(number: Int?, choice: ChoiceGroup.Choice, ends: Boolean, onClick: () -> Unit) {
    LineToPress(onClick, Modifier.fillMaxWidth().testTag(CHOICE_ROW)) {
        Row(
            Modifier.heightIn(min = Sizes.choice).padding(start = Sizes.near, top = Sizes.near, end = Sizes.near, bottom = Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.margin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (LocalKeyNames.current != null) Seal(number)
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                Text(choice.label, style = MaterialTheme.typography.bodyLarge)
                choice.detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                if (ends) Text(ENDS_HERE, style = MaterialTheme.typography.bodyMedium, color = Palette.danger)
            }
        }
    }
}

/** The tag each choice's row is found by in tests. */
const val CHOICE_ROW = "choice row"

/** What a choice that ends the adventure early says under its label. */
const val ENDS_HERE = "Ends the adventure"
