package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Medallion
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.WholeWords
import com.yonatankarp.reroll.ui.sheet.glyph

/**
 * A pick drawn as a tile: the seal of its [number] key on its corner where it has one, its label, with a star when
 * it is the one suggested and not yet chosen, and the line under it, wrapped whole, unless it is [bare]; the tile grows
 * to hold it. A pick the character can have or not ([toggles]) is read out as checked while the character has it, and washed and edged in
 * gold; any other, such as a ready hero, is a tile to press. A pick with more to it has a Details
 * button under it where [onDetails] is given, drawn with [details]; pressing the tile calls [onPick]. A [portrait], where
 * there is one, stands in a medallion in place of its small picture.
 */
@Composable
internal fun PickCard(
    choice: Creation.Choice,
    onPick: () -> Unit,
    onDetails: (() -> Unit)?,
    modifier: Modifier = Modifier,
    toggles: Boolean = true,
    number: Int? = null,
    bare: Boolean = false,
    details: Modifier = Modifier,
    portrait: ImageBitmap? = null,
    quietLine: Boolean = false,
) {
    val chosen = toggles && choice.selected
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.line)) {
        BookCard(onPick, Modifier.fillMaxWidth().weight(1f), chosen = choice.selected.takeIf { toggles }, number = number, checks = true) {
            Face(choice, chosen, bare, portrait, quietLine)
        }
        if (onDetails != null && choice.detail != null) {
            BookButton(DETAILS, onDetails, details.fillMaxWidth(), description = "$DETAILS of ${choice.label}")
        }
    }
}

/**
 * What a pick's tile says: its [portrait] or else its picture, where it has one, its label and star, and the line under it unless [bare], all in
 * ink, the line muted where it is [quietLine], the picture gilt once [chosen].
 */
@Composable
private fun Face(choice: Creation.Choice, chosen: Boolean, bare: Boolean, portrait: ImageBitmap?, quietLine: Boolean) {
    val struck = Color.Unspecified
    Pictured(choice.icon?.glyph, chosen, portrait) {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            val type = MaterialTheme.typography
            Text(
                choice.label, Modifier.weight(1f, fill = false), style = type.titleMedium, color = struck,
                autoSize = WholeWords(listOf(type.titleMedium.fontSize, type.labelMedium.fontSize)),
            )
            // One mark at a time: once the suggested pick is chosen, the check stands in for its star.
            if (choice.recommended && !chosen) {
                Icon(Glyph.Star.vector, null, Modifier.size(Sizes.icon).semantics { contentDescription = SUGGESTED }, tint = Palette.brass)
            }
        }
        if (!bare) choice.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = if (quietLine) Palette.muted else struck) }
    }
}

/**
 * A tile's words ([content]) in its margins, after the small [picture] where it has one, in ink, its picture in gold
 * once [chosen] and in ink otherwise; a [portrait], where there is one, in a medallion in the picture's place. The picture is read out as nothing, since the words beside it are. A pictured
 * tile's margins are a little narrower, the start's since the drawing has its own air and the end's to just clear the
 * foil check, so a long name in the title face keeps a narrow tile's line whole.
 */
@Composable
internal fun Pictured(picture: Glyph?, chosen: Boolean, portrait: ImageBitmap? = null, content: @Composable () -> Unit) {
    // A portrait's rim is its own frame, so its tile's margins are narrower still, keeping a class's name whole three across.
    val margins = if (portrait != null) {
        PaddingValues(start = Sizes.near, top = Sizes.near, end = Sizes.wide + Sizes.near, bottom = Sizes.near)
    } else if (picture == null) {
        PaddingValues(start = Sizes.margin, top = Sizes.apart, end = Sizes.wide + Sizes.apart, bottom = Sizes.apart)
    } else {
        PaddingValues(start = Sizes.apart, top = Sizes.apart, end = Sizes.wide + Sizes.near, bottom = Sizes.apart)
    }
    Row(Modifier.padding(margins), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
        when {
            portrait != null -> Box(Modifier.testTag(TILE_PORTRAIT)) { Medallion("", Sizes.medallion, picture = portrait) }
            picture != null -> Icon(picture.vector, null, Modifier.size(Sizes.tilePicture).testTag(TILE_PICTURE), tint = if (chosen) Palette.edge else Palette.ink)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Sizes.capGap)) { content() }
    }
}

/** The button under a pick that opens what more there is to it. */
internal const val DETAILS = "Details"

/** The test tag of the picture on a tile. */
internal const val TILE_PICTURE = "tile picture"

/** The test tag of the portrait on a ready hero's tile. */
internal const val TILE_PORTRAIT = "tile portrait"

/** How the star on the pick suggested is read out. */
internal const val SUGGESTED = "Suggested"
