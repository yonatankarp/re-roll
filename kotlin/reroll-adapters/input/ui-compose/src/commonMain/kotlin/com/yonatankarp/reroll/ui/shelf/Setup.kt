package com.yonatankarp.reroll.ui.shelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.OPENING
import com.yonatankarp.reroll.ui.frame.TRY_AGAIN
import com.yonatankarp.reroll.ui.frame.Waiting
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.frame.movedByArrows
import com.yonatankarp.reroll.ui.look.Book
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.KeyHint
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Pinned
import com.yonatankarp.reroll.ui.look.Plate
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.paper

/**
 * The setup of a new run: the adventure's cover in its plate, its title, levels and blurb, then each of its rule
 * system's settings, headed by its name, as tiles to choose one of ([onChoose]), the one chosen deep oxblood with a
 * check, each tile numbered across the settings with the wax seal of the key that chooses it; then Begin, which sends
 * up the options chosen ([onBegin]), and Back to the shelf ([onBack]). With no settings it shows the adventure, Begin
 * and Back; while the adventure opens, it says so, and where opening it fails, why, with Try again ([onRetry]). The
 * arrows move between the tiles and Return chooses the one with the focus. On a desktop it is the open
 * book, the adventure on the left page and the settings on the right, Back, the keys and Begin at its foot; on a tablet
 * or a phone one page, Back at its top and Begin pinned at its foot, a setting's tiles one above the other on a phone
 * and side by side on a tablet.
 */
@Composable
fun Setup(
    screen: SetupScreen,
    width: WidthClass,
    onChoose: (SystemSetting.Id, Option.Id) -> Unit,
    onBegin: (Map<SystemSetting.Id, Option.Id>) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
) {
    val offer = screen.offer
    val settings = when (offer) {
        is SetupScreen.Offer.Settings -> offer
        SetupScreen.Offer.Opening, is SetupScreen.Offer.Refused, is SetupScreen.Offer.Failed -> null
    }
    val tiles = settings?.settings.orEmpty().flatMap { setting -> setting.options.map { setting.id to it.id } }
    val numbers = remember { NumberKeys() }
    val keys = Modifier.onKeyEvent { event ->
        val tile = numbers.picked(event)?.let { tiles.getOrNull(it - 1) }
        tile?.let { (setting, option) -> onChoose(setting, option) }
        tile != null
    }.holdsTheKeyboard(settings != null, fromTheTop = true)
    val begin = settings?.let { { onBegin(it.chosen) } }
    when (width) {
        WidthClass.Desktop -> Book(
            left = { Adventure(screen, phone = false) },
            right = {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                    Offered(offer, width, onChoose, onRetry)
                }
                Row(Modifier.padding(top = Sizes.margin), verticalAlignment = Alignment.CenterVertically) {
                    BookButton(BACK, onBack, look = ButtonLook.Text, description = BACK_SAID, glyph = Glyph.Back)
                    Spacer(Modifier.weight(1f))
                    if (tiles.isNotEmpty()) {
                        KeyHint(listOf(Glyph.ArrowLeft, Glyph.ArrowRight), "choose", TILES_SAID, Modifier.padding(end = Sizes.wide))
                    }
                    begin?.let { BookButton(BEGIN, it, look = ButtonLook.Filled) }
                }
            },
            modifier = keys,
        )
        WidthClass.Tablet, WidthClass.Phone -> Column(Modifier.fillMaxSize().paper().then(keys)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
                verticalArrangement = Arrangement.spacedBy(Sizes.margin),
            ) {
                BookButton(BACK, onBack, look = ButtonLook.Text, description = BACK_SAID, glyph = Glyph.Back)
                Adventure(screen, phone = true)
                Offered(offer, width, onChoose, onRetry = null)
            }
            begin?.let { Pinned { BookButton(BEGIN, it, Modifier.weight(1f), look = ButtonLook.Filled) } }
            if (offer is SetupScreen.Offer.Failed) Pinned { BookButton(TRY_AGAIN, onRetry, Modifier.weight(1f), look = ButtonLook.Filled) }
        }
    }
}

/** The adventure: its cover in a plate, filling a desktop's page down to its words or across a phone's, its title, levels and blurb. */
@Composable
private fun ColumnScope.Adventure(screen: SetupScreen, phone: Boolean) {
    val plate = if (phone) Modifier.fillMaxWidth().aspectRatio(WIDE) else Modifier.weight(1f).fillMaxWidth()
    Plate(plate) { Cover(screen.adventure.title, screen.cover) }
    Column(Modifier.padding(top = Sizes.wide), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Heading(screen.adventure.title)
        screen.adventure.levels?.let { Text("Levels $it", style = MaterialTheme.typography.labelMedium) }
        screen.adventure.blurb?.let { Text(it, style = MaterialTheme.typography.displayLarge) }
    }
}

/**
 * What the player is offered: that the adventure is being opened, why it cannot be played, that opening it failed with
 * Try again ([onRetry], none where the page pins it), or its settings' tiles, numbered across them.
 */
@Composable
private fun Offered(offer: SetupScreen.Offer, width: WidthClass, onChoose: (SystemSetting.Id, Option.Id) -> Unit, onRetry: (() -> Unit)?) {
    when (offer) {
        SetupScreen.Offer.Opening -> Waiting(OPENING)
        is SetupScreen.Offer.Refused -> NoticeLine(offer.notice)
        is SetupScreen.Offer.Failed -> key(offer.attempt) { NoticeLine(offer.notice, onRetry = onRetry) }
        is SetupScreen.Offer.Settings -> {
            var before = 0
            offer.settings.forEach { setting ->
                Setting(setting, offer.chosen[setting.id], before, width, onChoose)
                before += setting.options.size
            }
        }
    }
}

/**
 * A setting under its name, its options as tiles, the one [chosen] deep oxblood, each with the seal of its number,
 * counting on from the [before] tiles of the settings above it.
 */
@Composable
private fun Setting(setting: SystemSetting, chosen: Option.Id?, before: Int, width: WidthClass, onChoose: (SystemSetting.Id, Option.Id) -> Unit) {
    Heading(setting.label, Modifier.padding(top = Sizes.near))
    // The seals stand out past the tiles' corners, so the group leaves them room.
    val group = Modifier.fillMaxWidth().padding(top = Sizes.near, start = Sizes.near).selectableGroup()
        .semantics { contentDescription = setting.label }.movedByArrows()
    val tile = @Composable { place: Int, option: Option, modifier: Modifier ->
        val isChosen = option.id == chosen
        BookCard({ onChoose(setting.id, option.id) }, modifier, chosen = isChosen, number = before + place + 1) {
            Box(Modifier.heightIn(min = Sizes.tile).padding(start = Sizes.margin, end = Sizes.wide + Sizes.apart), contentAlignment = Alignment.CenterStart) {
                Text(option.label, style = MaterialTheme.typography.titleMedium, color = if (isChosen) Palette.foil else Color.Unspecified)
            }
        }
    }
    when (width) {
        WidthClass.Phone -> Column(group, verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
            setting.options.forEachIndexed { place, option -> tile(place, option, Modifier.fillMaxWidth()) }
        }
        WidthClass.Tablet, WidthClass.Desktop -> Row(group, horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
            setting.options.forEachIndexed { place, option -> tile(place, option, Modifier.weight(1f)) }
        }
    }
}

/** What Back and Begin say, and what Back and the keys' hint are read out as. */
private const val BACK = "Back"
private const val BACK_SAID = "Back to the adventures"
private const val BEGIN = "Begin the adventure"
private const val TILES_SAID = "Arrow keys move between the options; Return chooses; each option's number key chooses it directly"
