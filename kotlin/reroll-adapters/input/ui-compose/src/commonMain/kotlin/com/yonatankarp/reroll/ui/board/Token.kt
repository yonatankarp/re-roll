package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.chosen
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * [fighter]'s token, [size] across: its [picture] in a disc, or its initials where it has none (the first letters of
 * its name's first two words, so "Goblin 1" and "Goblin 2" stay apart), ringed in its side's
 * colour, with a gilt ring outside that while it is its turn, a ring of the selection's colour outside that while it is
 * chosen as a target, with how many times at its foot where it is more than once, and the [shield] it has against the
 * player, if it is shown, on its shoulder. It is read out by its fighter's name, then whether it is chosen and how many
 * times, then its cover's words while the shield shows, which are read out as it shows.
 */
@Composable
fun Token(fighter: Combat.Fighter, picture: ImageBitmap?, size: Dp, modifier: Modifier = Modifier, shield: Combat.Cover? = null) {
    val scheme = Palette
    val side = when (fighter.side) {
        Combat.Side.Ally -> Battle.ally
        Combat.Side.Enemy -> scheme.danger
    }
    val acting = if (fighter.acting) Modifier.border(Battle.actingRing, scheme.gilt, CircleShape).padding(Battle.actingRing) else Modifier
    val marked = if (fighter.chosen > 0) Modifier.border(Battle.chosenRing, scheme.chosen, CircleShape).padding(Battle.chosenRing) else Modifier
    val chosenSaid = when (fighter.chosen) {
        0 -> null
        1 -> CHOSEN
        else -> "$CHOSEN ${fighter.chosen} $TIMES"
    }
    Box(
        modifier.size(size).clearAndSetSemantics {
            contentDescription = listOfNotNull(fighter.name, chosenSaid, shield?.said).joinToString(", ")
            if (shield != null) liveRegion = LiveRegionMode.Polite
        },
    ) {
        Box(
            Modifier.fillMaxSize().then(marked).then(acting)
                .border(Battle.tokenRing, side, CircleShape).padding(Battle.tokenRing)
                .clip(CircleShape).background(if (picture == null) side else scheme.vellum),
            contentAlignment = Alignment.Center,
        ) {
            when (picture) {
                null -> {
                    // The initials grow with the token, so a zoomed board's stay in proportion.
                    val letter = with(LocalDensity.current) { (size * Battle.INITIAL_SHARE).toSp() }
                    Text(initials(fighter.name), style = MaterialTheme.typography.titleMedium.copy(fontSize = letter, lineHeight = letter), color = scheme.parchment)
                }
                else -> Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        if (fighter.chosen > 1) Count(fighter.chosen, Modifier.align(Alignment.BottomCenter).offset(y = Battle.shieldOut).wrapContentSize(unbounded = true))
        // On the token's shoulder, standing out past its ring so the face stays in view, and whole however small the token is.
        shield?.let { Shield(it, Modifier.align(Alignment.TopEnd).offset(x = Battle.shieldOut, y = -Battle.shieldOut).wrapContentSize(unbounded = true)) }
    }
}

/** The shield on a token, its [cover]'s mark on it, such as "+2". */
@Composable
private fun Shield(cover: Combat.Cover, modifier: Modifier) {
    Box(
        modifier.background(Battle.shield, Battle.shieldShape).border(Sizes.line, Palette.gilt, Battle.shieldShape)
            .padding(horizontal = Sizes.near / 2),
        contentAlignment = Alignment.Center,
    ) {
        Text(cover.mark, style = MaterialTheme.typography.labelSmall, color = Palette.vellum, softWrap = false)
    }
}

/** How many times a fighter is [chosen] as a target, on a mark at its token's foot. */
@Composable
private fun Count(chosen: Int, modifier: Modifier) {
    Box(modifier.background(Palette.chosen, CircleShape).padding(horizontal = Sizes.near / 2), contentAlignment = Alignment.Center) {
        Text("×$chosen", style = MaterialTheme.typography.labelSmall, color = Palette.vellum, softWrap = false)
    }
}

/** What a token chosen as a target is read out as, after its name. */
internal const val CHOSEN = "chosen"

/** What follows how many times a token is chosen, when read out. */
private const val TIMES = "times"

/** The first letters of up to the first two words of [name], in capitals. */
internal fun initials(name: String): String =
    name.split(' ').filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1) }.uppercase()
