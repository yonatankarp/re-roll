package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.board.THEIR_TURN
import com.yonatankarp.reroll.ui.board.TurnTag
import com.yonatankarp.reroll.ui.board.inTurn
import com.yonatankarp.reroll.ui.frame.FALLEN
import com.yonatankarp.reroll.ui.look.Medallion
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * Who travels, at the table's edge under the plate: each of the [party] in a seat, as [seated] puts them, with their
 * portrait from [pictures] where it is read (on a desktop's page; [compact], on one page, the seats leave it out),
 * their name's short form, a bar of the hit points they have left where their sheet shows them, and the first figure
 * their sheet keeps in view, such as hit points. The player's own seat, the first of the party, is rimmed in gilt, its
 * portrait larger, and says it is theirs. Each seat is read out as one: the full name, whether it is the player's own,
 * then its figure by its label. Once the player's hero has [fallen], their seat says so, as the bar does. A row of
 * seats wider than its room scrolls along. In a fight, each seat of one of the fighters in [turns], in the order they act,
 * is tagged and read out with its place in it, and the seat whose turn it is says so.
 */
@Composable
internal fun Seats(
    party: List<Sheet>,
    fallen: Boolean,
    pictures: Map<PicturePath, ImageBitmap>,
    compact: Boolean,
    modifier: Modifier = Modifier,
    turns: List<Combat.Fighter> = emptyList(),
) {
    val own = party.firstOrNull()
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(Sizes.near, Alignment.CenterHorizontally),
    ) {
        seated(party).forEach { member ->
            val mine = member == own
            val place = turns.indexOfFirst { it.id == member.actor }
            Seat(member, mine, fallen && mine, member.picture?.let(pictures::get), compact, (place + 1).takeIf { place >= 0 }, turns.getOrNull(place)?.acting == true)
        }
    }
}

/**
 * One seat at the table: [member]'s, whether it is the player's [own], whose hero has [fallen], with its [picture] unless
 * [compact], and in a fight its [place] in the turn order and whether it is their turn ([acting]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Seat(member: Sheet, own: Boolean, fallen: Boolean, picture: ImageBitmap?, compact: Boolean, place: Int?, acting: Boolean) {
    // Shown and read: the fallen hero's word, else the first figure, by its label when read.
    val (figure, read) = if (fallen) FALLEN to FALLEN else member.summary.firstOrNull().let { row -> row?.value to row?.let { "${it.label} ${it.value}" } }
    val shape = RoundedCornerShape(Sizes.near)
    val rim = if (own) Modifier.border(Sizes.rule, Palette.gilt, shape) else Modifier.border(Sizes.line, Palette.cardEdge, shape)
    val short = shortForm(member.title)
    // A name cut to its short form shows whole on hover or a long press.
    TooltipBox(
        TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        { PlainTooltip { Text(member.title) } },
        rememberTooltipState(),
        enableUserInput = short != member.title,
    ) {
        Row(
            // Read as one by its description alone; its words are not read again.
            Modifier.fillMaxHeight().clearAndSetSemantics {
                contentDescription = listOfNotNull(member.title, YOURS.takeIf { own }, read, place?.let(::inTurn)).joinToString(", ")
                if (acting) stateDescription = THEIR_TURN
            }
                .background(Palette.vellum, shape).then(rim).padding(Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.near),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!compact) Medallion(member.title, if (own) Sizes.ownMedallion else Sizes.medallion, picture = picture)
            Column(Modifier.width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2), verticalAlignment = Alignment.CenterVertically) {
                    place?.let { TurnTag(it, acting) }
                    Text(listOfNotNull(short, YOURS.takeIf { own }).joinToString(" · "), style = MaterialTheme.typography.titleSmall, color = Palette.ink, softWrap = false)
                }
                member.health?.let { HitPointBar(it, own, if (compact) Sizes.compactSeatBar else Sizes.seatBar) }
                figure?.let { Text(it, style = MaterialTheme.typography.bodySmall, softWrap = false) }
            }
        }
    }
}

/** A bar of the hit points [health] has left, at least [least] wide: gilt for the player's [own], ink for a companion's. */
@Composable
private fun HitPointBar(health: Sheet.Health, own: Boolean, least: Dp) {
    val round = RoundedCornerShape(Sizes.seatBarHeight)
    Box(Modifier.testTag(SEAT_BAR).fillMaxWidth().widthIn(min = least).height(Sizes.seatBarHeight).background(Palette.band, round)) {
        Box(Modifier.testTag(SEAT_BAR_LEFT).fillMaxWidth(health.share).fillMaxHeight().background(seatBarFill(own), round))
    }
}

/** The fill of a seat's bar of hit points: gilt for what is the player's [own], ink for a companion's, never red. */
@Composable
private fun seatBarFill(own: Boolean) = if (own) Palette.gilt else Palette.ink

/** A seat's bar of hit points, and the part of it filled by what is left, for a test to find. */
internal const val SEAT_BAR = "seatBar"
internal const val SEAT_BAR_LEFT = "seatBarLeft"

/**
 * [party] as they sit at the table: the player's own seat, the first given, in the middle, the companions in their
 * order round it, the earlier half of them, rounded up, to its left.
 */
internal fun <T> seated(party: List<T>): List<T> {
    val own = party.firstOrNull() ?: return party
    val companions = party.drop(1)
    val left = (companions.size + 1) / 2
    return companions.take(left) + own + companions.drop(left)
}

/** A name's short form for a seat's tight room: its first word. */
internal fun shortForm(name: String): String = name.trim().substringBefore(' ')

/** What the player's own seat says it is. */
internal const val YOURS = "you"
