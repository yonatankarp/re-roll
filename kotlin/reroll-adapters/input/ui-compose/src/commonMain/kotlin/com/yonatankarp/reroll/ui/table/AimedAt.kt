package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * The actions narrowed to those aimed at [fighter], picked on the board: its name and how hard it is to hit, where the
 * system says, then the [aimed] choices in their
 * groups, numbered from 1 as the number keys pick them, or where there are none the system's words for why; the heading
 * and the words read out as they show. All actions ([onBack]) puts the pick away. A choice pressed goes to [onChoose];
 * those in [endsEarly] say they end the adventure.
 */
@Composable
fun AimedAt(
    fighter: Combat.Fighter,
    aimed: List<ChoiceGroup>,
    endsEarly: Set<Option.Id>,
    onChoose: (ChoiceGroup.Choice) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        BookButton(ALL_ACTIONS, onBack, glyph = Glyph.Back)
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            Subheading("$AIMED_AT ${fighter.name}")
            fighter.armour?.let { Text(it, color = Palette.ink, style = MaterialTheme.typography.bodyMedium) }
            if (aimed.isEmpty()) fighter.whyNot?.let { Text(it, color = Palette.accent, style = MaterialTheme.typography.titleSmall) }
        }
        ChoiceList(aimed, endsEarly, onChoose)
    }
}

/** What the button that puts the pick away, back to every action, says. */
const val ALL_ACTIONS = "All actions"

/** What the heading of the actions narrowed to a fighter says before its name. */
const val AIMED_AT = "Aimed at"
