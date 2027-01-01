package com.yonatankarp.reroll.ui.moment

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Medallion
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.sheet.glyph

/**
 * A moment drawn above the choices, such as treasure found or a rest taken: its title, with its icon beside it and its
 * aside at the far end, its lines one under the other, a row for each of the party it tells of, and its footer under a
 * rule; a moment to celebrate, such as a level reached, with a broader rule along its top and its title centred. It is news, so a screen reader reads it out as it comes. It comes in each
 * time what it says changes: it rises into place as it fades in, its lines follow one by one, and a glint sweeps across
 * it once. Where the system asks for less motion ([LocalStill]), it is whole from the first frame, with no glint.
 * On a phone, while a level's picks are made, the card folds to the one choosing, with a line naming those done and
 * Show, which unfolds their rows, so the picks stay in view under it; whether it is unfolded is the card's own.
 */
@Composable
fun MomentCard(card: Card, modifier: Modifier = Modifier) {
    val whole = arrivalOf(card)
    val still = LocalStill.current
    // What it says, its look aside: a level's card that is a fanfare on the first pick alone does not come in again on the
    // next, nor as the one choosing goes on to another kind of pick.
    val chooserKept = card.members.map { if (it.step == Card.Member.Step.Choosing) it.copy(note = null) else it }
    val says = listOf(card.title, card.icon, card.aside, card.lines, chooserKept, card.footer)
    val clock = remember(says) { Animatable(if (still) whole.toFloat() else 0f) }
    LaunchedEffect(says) { clock.animateTo(whole.toFloat(), tween(whole, easing = LinearEasing)) }
    val folds = LocalWidthClass.current == WidthClass.Phone && card.members.any { it.step == Card.Member.Step.Choosing }
    var unfolded by rememberSaveable(card.title) { mutableStateOf(false) }
    val done = card.members.filter { it.step == Card.Member.Step.Done }
    val members = if (folds && !unfolded) card.members - done.toSet() else card.members
    // A hero gaining two levels at once has a finished row beside the one still choosing: they are not done yet.
    val choosing = card.members.filter { it.step == Card.Member.Step.Choosing }.map { it.name }
    val doneNames = done.map { it.name }.distinct() - choosing.toSet()
    val title = if (card.fanfare && !folds) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium
    val shape = MaterialTheme.shapes.medium
    val glow = Palette.glow
    val rise = with(LocalDensity.current) { Sizes.rise.toPx() }
    Surface(
        modifier.fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .graphicsLayer {
                val came = CARD_RISE.at(clock.value)
                alpha = came
                translationY = (1 - came) * rise
            }
            .clip(shape)
            .drawWithContent {
                drawContent()
                val swept = GLINT.at(clock.value)
                if (swept > 0f && swept < 1f) {
                    val from = size.width * (2 * swept - 1)
                    drawRect(
                        Brush.linearGradient(
                            0.35f to Color.Transparent, 0.5f to glow, 0.65f to Color.Transparent,
                            start = Offset(from, 0f), end = Offset(from + size.width, 0f),
                        ),
                    )
                }
            },
        shape = shape,
        color = Palette.panel,
        border = BorderStroke(Sizes.line, Palette.edge),
    ) {
        Column {
            HorizontalDivider(thickness = if (card.fanfare) Sizes.fanfareRule else Sizes.ring, color = Palette.edge)
            Column(Modifier.padding(Sizes.margin), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (card.fanfare) Arrangement.Center else Arrangement.spacedBy(Sizes.near),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    card.icon?.let { icon ->
                        when (icon) {
                            Card.Icon.Coin -> Coin()
                            Card.Icon.ShortRest -> Icon(Glyph.ShortRest.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink)
                            Card.Icon.LongRest -> Icon(Glyph.LongRest.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink)
                        }
                    }
                    Text(
                        card.title,
                        if (card.fanfare) Modifier else Modifier.weight(1f),
                        style = title,
                    )
                    card.aside?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Palette.muted) }
                }
                val arriving = { place: Int ->
                    Modifier.graphicsLayer {
                        val came = lineArrival(place).at(clock.value)
                        alpha = came
                        translationY = (1 - came) * rise
                    }
                }
                card.lines.forEachIndexed { place, line ->
                    if (place > 0) HorizontalDivider(thickness = Sizes.line, color = Palette.gold)
                    Text(line, arriving(place), style = MaterialTheme.typography.bodyLarge)
                }
                members.forEachIndexed { place, member ->
                    HorizontalDivider(thickness = Sizes.line, color = Palette.cardEdge)
                    MemberRow(member, arriving(card.lines.size + place))
                }
                if (folds && doneNames.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                        Text(doneLine(doneNames), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Palette.muted)
                        BookButton(
                            if (unfolded) HIDE else SHOW,
                            { unfolded = !unfolded },
                            Modifier.semantics { stateDescription = if (unfolded) SHOWN else HIDDEN },
                            description = "${if (unfolded) HIDE else SHOW} $THE_DONE",
                        )
                    }
                }
                card.footer?.let {
                    HorizontalDivider(thickness = Sizes.rule, color = Palette.gold)
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/**
 * One of the party as a card tells of them: their medallion, their heading with their figure beside it and its gain
 * in ink after it (under it on a phone, so nothing collides), the note under them, and their mark
 * at the end; read out as one. In a moment still under way, one done has a gold check in place of
 * their mark, and the one choosing stands on a band, their note in ink, with a gold quill before their mark; each
 * mark is read out by its word, so neither rests on colour.
 */
@Composable
private fun MemberRow(member: Card.Member, modifier: Modifier) {
    val gain = member.gain?.let { "+$it" }
    val step = member.step?.let(::wordOf)
    val said = listOfNotNull(member.heading, member.figure, gain, member.note, step).joinToString(", ")
    val choosing = member.step == Card.Member.Step.Choosing
    Row(
        modifier.fillMaxWidth()
            .then(if (choosing) Modifier.background(Palette.band, MaterialTheme.shapes.small).padding(Sizes.near) else Modifier)
            .clearAndSetSemantics { contentDescription = said },
        horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Medallion(member.name, Sizes.medallion)
        Column(Modifier.weight(1f)) {
            val heading: @Composable () -> Unit = {
                // Its last word kept with the one before, so "level 2" never breaks over a line on a phone.
                Text(member.heading.replace(LAST_SPACE, "\u00A0"), style = MaterialTheme.typography.titleSmall)
            }
            val figure: @Composable () -> Unit = {
                member.figure?.let {
                    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                        gain?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Palette.ink) }
                    }
                }
            }
            if (LocalWidthClass.current == WidthClass.Phone) {
                heading()
                figure()
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    heading()
                    figure()
                }
            }
            member.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = if (choosing) Palette.ink else Palette.muted) }
        }
        when (member.step) {
            Card.Member.Step.Done -> Icon(Glyph.Check.vector, step, Modifier.size(Sizes.icon), tint = Palette.edge)
            Card.Member.Step.Choosing -> {
                Icon(Glyph.Quill.vector, step, Modifier.size(Sizes.icon), tint = Palette.edge)
                member.mark?.let { Icon(it.glyph.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink) }
            }
            null -> member.mark?.let { Icon(it.glyph.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink) }
        }
    }
}

/** The line a folded card tells those done in: "Tobin is done", "Tobin and Bram are done", "Tobin, Bram and Oren are done". */
internal fun doneLine(names: List<String>): String = when (names.size) {
    1 -> "${names.single()} is done"
    else -> "${names.dropLast(1).joinToString(", ")} and ${names.last()} are done"
}

/** The button that unfolds the rows of those done on a folded card. */
internal const val SHOW = "Show"

/** The button that folds them away again. */
internal const val HIDE = "Hide"

/** What Show and Hide are read out as acting on. */
internal const val THE_DONE = "the party's levels"

/** How Show and Hide read out that the rows of those done are shown. */
internal const val SHOWN = "Shown"

/** How Show and Hide read out that the rows of those done are hidden. */
internal const val HIDDEN = "Hidden"

/** The last space of a heading, before its last word. */
private val LAST_SPACE = Regex(" (?=\\S+$)")

/** The word a member's [step] is read out by and its mark is labelled with. */
internal fun wordOf(step: Card.Member.Step): String = when (step) {
    Card.Member.Step.Done -> "done"
    Card.Member.Step.Choosing -> "choosing"
}

/** A part of the card's coming in: it starts [delay] milliseconds after the card does and takes [length]. */
private data class Arrival(val delay: Int, val length: Int) {
    /** How far this part has come in, eased, from nothing to whole (1), [time] milliseconds after the card began to. */
    fun at(time: Float): Float = FastOutSlowInEasing.transform(((time - delay) / length).coerceIn(0f, 1f))

    val end: Int get() = delay + length
}

/** The card rising into place as it fades in. */
private val CARD_RISE = Arrival(0, 450)

/** The glint sweeping across the card once it has begun to rise. */
private val GLINT = Arrival(300, 900)

/** The card's line at [place] rising into place, each a little after the one above it. */
private fun lineArrival(place: Int) = Arrival(250 + place * 140, 350)

/** How long [card] takes to come in wholly, its last line or row and its glint included, in milliseconds. */
private fun arrivalOf(card: Card): Int = maxOf(CARD_RISE.end, GLINT.end, lineArrival(card.lines.size + card.members.size - 1).end)
