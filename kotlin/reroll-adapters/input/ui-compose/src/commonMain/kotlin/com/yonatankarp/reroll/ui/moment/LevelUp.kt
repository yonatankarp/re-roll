package com.yonatankarp.reroll.ui.moment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * Whether this step is a level's choice, such as a skill or a spell gained, drawn as plain picks: it has neither ways
 * in nor a hero card, which the making of a hero always has one of.
 */
val Creation.isLevelUp: Boolean get() = doors.isEmpty() && hero == null

/**
 * A level's choice, drawn in place of the choices: its heading, the words under it, and its picks as cards, each with
 * its label and the line under it, sent up as pressed ([onPick]); a pick with more to it has Details under its card,
 * which opens it ([onDetails]). As the details shown ([details]) are put away, the keyboard's focus goes back to the
 * Details they were opened by.
 */
@Composable
fun LevelUp(creation: Creation, width: WidthClass, details: Creation.Choice?, onPick: (Option.Id) -> Unit, onDetails: (Creation.Choice) -> Unit) {
    val opened = remember(creation) { creation.choices.associateWith { FocusRequester() } }
    var lastShown by remember { mutableStateOf<Creation.Choice?>(null) }
    LaunchedEffect(details) {
        if (details == null) lastShown?.let { opened[it]?.requestFocus() }
        lastShown = details
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
        Subheading(creation.heading)
        creation.intro?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        SideBySide(creation.choices, width) { choice, modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                BookCard({ onPick(choice.option) }, Modifier.fillMaxWidth().weight(1f)) {
                    Column(Modifier.padding(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                        Text(choice.label, style = MaterialTheme.typography.titleMedium)
                        choice.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
                if (choice.detail != null) {
                    BookButton(
                        "Details", { onDetails(choice) }, Modifier.fillMaxWidth().focusRequester(opened.getValue(choice)),
                        description = "Details of ${choice.label}",
                    )
                }
            }
        }
    }
}
