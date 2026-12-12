package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * The fight's turn order under its title: each fighter in the order they act, their token from [pictures], and, unless
 * [compact], as a phone's narrow page draws it, their name and the rule system's words for how they stand under it. The
 * one whose turn it is is marked, said to be, and scrolled to: an order longer than the row scrolls along it.
 */
@Composable
fun TurnOrder(combat: Combat, pictures: Map<PicturePath, ImageBitmap>, compact: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Text(combat.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = Palette.label)
        val along = rememberScrollState()
        val entry = if (compact) Battle.orderToken + Sizes.near * 2 else Battle.orderEntry
        val (step, gap) = with(LocalDensity.current) { (entry + Sizes.near).toPx() to Sizes.near.toPx() }
        val acting = combat.fighters.indexOfFirst { it.acting }
        // Once the row is measured, it is scrolled to put the one whose turn it is in its middle, as far as it goes.
        LaunchedEffect(acting, step) {
            if (acting < 0) return@LaunchedEffect
            val most = snapshotFlow { along.maxValue }.first { it != Int.MAX_VALUE }
            val room = combat.fighters.size * step - gap - most
            along.scrollTo(((acting + 0.5f) * step - room / 2).roundToInt().coerceIn(0, most))
        }
        Row(Modifier.horizontalScroll(along), horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
            combat.fighters.forEach { fighter ->
                key(fighter.id) { InOrder(fighter, fighter.picture?.let(pictures::get), compact, Modifier.width(entry)) }
            }
        }
    }
}

/**
 * One fighter in the turn order, read out as one: name, how they stand, and whether it is their turn; [compact], their
 * token alone, read out the same.
 */
@Composable
private fun InOrder(fighter: Combat.Fighter, picture: ImageBitmap?, compact: Boolean, modifier: Modifier) {
    val turn = if (fighter.acting) Modifier.background(Palette.band, RoundedCornerShape(Sizes.near)) else Modifier
    val said = if (compact) {
        Modifier.clearAndSetSemantics {
            contentDescription = (listOf(fighter.name) + fighter.details).joinToString(", ")
            if (fighter.acting) stateDescription = THEIR_TURN
        }
    } else {
        Modifier.semantics(mergeDescendants = true) { if (fighter.acting) stateDescription = THEIR_TURN }
    }
    Column(
        modifier.then(said).then(turn).padding(Sizes.near),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Sizes.near),
    ) {
        Token(fighter, picture, Battle.orderToken)
        if (!compact) {
            Text(fighter.name, style = MaterialTheme.typography.bodyMedium, color = Palette.ink, textAlign = TextAlign.Center)
            fighter.details.takeIf { it.isNotEmpty() }?.let {
                Text(it.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = Palette.muted, textAlign = TextAlign.Center)
            }
        }
    }
}

/** What a screen reader says of the fighter whose turn it is. */
internal const val THEIR_TURN = "Their turn"
