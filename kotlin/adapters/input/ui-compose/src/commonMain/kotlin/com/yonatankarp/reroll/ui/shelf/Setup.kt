package com.yonatankarp.reroll.ui.shelf

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * The setup of a new run: Back to the shelf ([onBack]), the adventure's cover, title, levels and blurb, then each of
 * its rule system's settings as a group of options to choose one of ([onChoose]), and Begin, which sends up the
 * options chosen ([onBegin]). With no settings it shows the adventure and Begin. On a phone a setting's options stand
 * one above the other; wider, side by side.
 */
@Composable
fun Setup(
    screen: SetupScreen,
    width: WidthClass,
    onChoose: (SystemSetting.Id, Option.Id) -> Unit,
    onBegin: (Map<SystemSetting.Id, Option.Id>) -> Unit,
    onBack: () -> Unit,
) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Sizes.margin), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Sizes.column).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
            BookButton("Back", onBack, description = "Back to the adventures")
            screen.cover?.let {
                Image(
                    it,
                    null,
                    Modifier.fillMaxWidth().height(Sizes.banner).clip(MaterialTheme.shapes.medium).testTag(COVER),
                    contentScale = ContentScale.Crop,
                )
            }
            Heading(screen.adventure.title)
            screen.adventure.levels?.let { Text("Levels $it", style = MaterialTheme.typography.labelMedium) }
            screen.adventure.blurb?.let { Text(it, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic) }
            when (val offer = screen.offer) {
                SetupScreen.Offer.Opening -> Unit
                SetupScreen.Offer.Refused ->
                    Text("This adventure can't be played: something in its files is wrong.", style = MaterialTheme.typography.bodyLarge)
                is SetupScreen.Offer.Settings -> {
                    offer.settings.forEach { setting -> Setting(setting, offer.chosen[setting.id], width, onChoose) }
                    BookButton("Begin the adventure", { onBegin(offer.chosen) }, Modifier.fillMaxWidth(), look = ButtonLook.Filled)
                }
            }
        }
    }
}

@Composable
private fun Setting(setting: SystemSetting, chosen: Option.Id?, width: WidthClass, onChoose: (SystemSetting.Id, Option.Id) -> Unit) {
    Subheading(setting.label)
    val group = Modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = setting.label }
    val choice = @Composable { option: Option, modifier: Modifier ->
        BookCard({ onChoose(setting.id, option.id) }, modifier, chosen = option.id == chosen) {
            Text(option.label, Modifier.padding(Sizes.apart), style = MaterialTheme.typography.titleMedium)
        }
    }
    when (width) {
        WidthClass.Phone -> Column(group, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            setting.options.forEach { choice(it, Modifier.fillMaxWidth()) }
        }
        WidthClass.Tablet, WidthClass.Desktop -> Row(group, horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
            setting.options.forEach { choice(it, Modifier.weight(1f)) }
        }
    }
}
