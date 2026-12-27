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
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The bar heading the actions while the player picks targets one at a time or aims an area: Back, which goes back to
 * choosing something else, and the system's words for how far it has got, read out as they change; then, once it can
 * be cast, the [cast] choice as the page's one next step. Each button presses its choice to [onChoose].
 */
@Composable
fun PickBar(picking: Combat.Picking, back: ChoiceGroup.Choice?, cast: ChoiceGroup.Choice?, onChoose: (ChoiceGroup.Choice) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        back?.let { BookButton(BACK, { onChoose(it) }, description = "$BACK, ${it.label}", glyph = Glyph.Back) }
        Text(
            picking.said,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = Palette.ink,
            style = MaterialTheme.typography.titleSmall,
        )
        cast?.let { BookButton(it.label, { onChoose(it) }, Modifier.fillMaxWidth(), look = ButtonLook.Primary) }
    }
}

/** What the bar's button that goes back to choosing something else says. */
const val BACK = "Back"
