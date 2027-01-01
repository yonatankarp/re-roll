package com.yonatankarp.reroll.ui.moment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.creation.Grid
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.creation.PickCard
import com.yonatankarp.reroll.ui.creation.cardColumns
import com.yonatankarp.reroll.ui.creation.keyed
import com.yonatankarp.reroll.ui.creation.numberOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A level's choice, a step that makes no hero, drawn in place of the choices: its heading, the words under it, and its
 * picks as tiles, the line under each muted, each with the seal of the number key that takes it where every pick has one, each sent up as pressed
 * ([onPick]); a pick with more to it has Details under its card, which opens it
 * ([onDetails]). As the details shown ([details]) are put away, the keyboard's focus goes back to the Details they were
 * opened by.
 */
@Composable
fun LevelUp(creation: Creation, width: WidthClass, details: Creation.Choice?, onPick: (Option.Id) -> Unit, onDetails: (Creation.Choice) -> Unit) {
    val opened = remember(creation) { creation.choices.associateWith { FocusRequester() } }
    var lastShown by remember { mutableStateOf<Creation.Choice?>(null) }
    LaunchedEffect(details) {
        if (details == null) lastShown?.let { opened[it]?.requestFocus() }
        lastShown = details
    }
    val keys = creation.keyed(Making.AllWaysIn)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
        Heading(creation.heading)
        creation.intro?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        Grid(creation.choices, width.cardColumns) { choice, room ->
            PickCard(
                choice, { onPick(choice.option) }, { onDetails(choice) }, room, toggles = false, number = keys.numberOf(choice.option),
                details = Modifier.focusRequester(opened.getValue(choice)), quietLine = true,
            )
        }
    }
}
