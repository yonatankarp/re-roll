package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Cartouche
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Medallion
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Shield
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * The hero as it stands, kept in view while it is made: its medallion beside its title and the line under it, its
 * main numbers in cartouches, its abilities on heater shields, six across or, [narrow], three, and what it brings, a
 * line each on hairlines. A [foldable] hero, above the step on one page, shows its medallion, title and line with a
 * chevron that unfolds the rest and folds it again; whether it is unfolded is the hero's own, like a scroll. Its
 * medallion shows its [picture], where it has one read, and its initial otherwise.
 */
@Composable
fun HeroCard(hero: Creation.Hero, modifier: Modifier = Modifier, foldable: Boolean = false, narrow: Boolean = foldable, picture: ImageBitmap? = null) {
    var unfolded by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().semantics { paneTitle = YOUR_HERO }, verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.margin), verticalAlignment = Alignment.CenterVertically) {
            Medallion(
                hero.title, if (foldable) Sizes.foldedMedallion else Sizes.heroMedallion,
                letter = if (foldable) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineLarge,
                picture = picture,
            )
            Column(Modifier.weight(1f)) {
                Text(hero.title, style = if (foldable) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium)
                Text(hero.subtitle, style = MaterialTheme.typography.bodyLarge, color = Palette.muted)
            }
            if (foldable) Unfolding(unfolded) { unfolded = !unfolded }
        }
        if (foldable) HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        if (!foldable || unfolded) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
                hero.numbers.forEach { Cartouche(it.label, it.value, it.note, Modifier.weight(1f)) }
            }
            hero.abilities.chunked(if (narrow) ABILITIES_NARROW else hero.abilities.size.coerceAtLeast(1)).forEach { row ->
                Shields(row)
            }
            if (hero.strengths.isNotEmpty()) Brings(hero)
        }
    }
}

/** A row of the hero's abilities, each on its shield, side by side. */
@Composable
private fun Shields(row: List<Sheet.Row>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
        row.forEach { Shield(it.label, it.value, it.note, Modifier.weight(1f)) }
    }
}

/** What the hero brings, under its head, a line each on hairlines. */
@Composable
private fun Brings(hero: Creation.Hero) {
    Column(Modifier.padding(top = Sizes.near)) {
        GroupHead("What ${hero.title} brings")
        Spacer(Modifier.size(Sizes.near))
        hero.strengths.forEach { strength ->
            HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
            Text(strength, Modifier.padding(vertical = Sizes.near), style = MaterialTheme.typography.bodyLarge)
        }
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
    }
}

/** The chevron that unfolds the hero folded above the step, and folds it again, read out with whether it is shown. */
@Composable
private fun Unfolding(unfolded: Boolean, onClick: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    Box(
        Modifier.focusRing(focused, CircleShape, Palette.focus).size(Sizes.fingertip)
            .clickable(presses, null, onClick = onClick)
            .semantics {
                contentDescription = YOUR_HERO
                stateDescription = if (unfolded) SHOWN else HIDDEN
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Glyph.Unfold.vector, null, Modifier.size(Sizes.icon).rotate(if (unfolded) HALF_TURN else 0f), tint = Palette.ink)
    }
}

/** How the hero is read out, and what its chevron on one page says it unfolds. */
internal const val YOUR_HERO = "Your hero"

/** How many of the hero's abilities stand side by side where the page is narrow. */
private const val ABILITIES_NARROW = 3

/** The chevron turned to point up once the hero is unfolded. */
private const val HALF_TURN = 180f
