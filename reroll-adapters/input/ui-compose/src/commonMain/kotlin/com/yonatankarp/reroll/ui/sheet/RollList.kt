package com.yonatankarp.reroll.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.dice.mark
import com.yonatankarp.reroll.ui.dice.readOut
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.onRule
import com.yonatankarp.reroll.ui.look.ruled

/**
 * The rolls for the journal, as given, on ruled paper ([ruled]) with each baseline on a rule: those of each answer
 * together, a line left between answers, and the round of a fight headed where it changes from the roll above. With
 * none: [NO_ROLLS].
 */
@Composable
fun RollList(rolls: List<List<Roll>>) {
    Column(Modifier.fillMaxWidth().ruled()) {
        if (rolls.isEmpty()) {
            Text(NO_ROLLS, Modifier.onRule(), color = Palette.muted, fontStyle = FontStyle.Italic, style = ruled(MaterialTheme.typography.bodyMedium))
        }
        var above: Int? = null
        rolls.forEachIndexed { at, answer ->
            if (at > 0) Spacer(Modifier.onRule())
            answer.forEach { roll ->
                roll.round?.takeIf { it != above }?.let { RoundHead(it, Modifier.onRule()) }
                above = roll.round
                RollRow(roll)
            }
        }
    }
}

/** The head of a fight's [round], in bold sans: "Round 3". */
@Composable
internal fun RoundHead(round: Int, modifier: Modifier = Modifier) {
    Text("Round $round", modifier.padding(top = Sizes.apart).semantics { heading() }, style = ruled(MaterialTheme.typography.titleSmall))
}

/**
 * One roll as a row on its rules: the die that counted leading it, its picture beside the face it shows, then who rolled in bold
 * sans and what was rolled, the arithmetic on the line under them in small print, and how it came out, a word and its mark: a
 * success or a hit in ink with a gold mark, in danger's red when a foe made it, and a failure or a miss muted. Read out as one: "Who · what · the arithmetic", then the outcome's word.
 */
@Composable
private fun RollRow(roll: Roll) {
    val outcome = roll.mark
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = roll.readOut },
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
    ) {
        roll.kept?.let { Kept(it) }
        Column(Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    withStyle(MaterialTheme.typography.titleSmall.toSpanStyle()) { append(roll.actor) }
                    append(" ${roll.label}")
                },
                Modifier.onRule(),
                style = ruled(MaterialTheme.typography.bodyLarge),
            )
            Text(roll.math, Modifier.onRule(), style = ruled(MaterialTheme.typography.bodyMedium))
        }
        outcome?.let {
            // A foe's success is harm to the party; the party's own is gained, its gold on the mark alone.
            val (mark, word) = when {
                !it.good -> Palette.muted to Palette.muted
                roll.foe -> Palette.danger to Palette.danger
                else -> Palette.edge to Palette.ink
            }
            Row(Modifier.onRule(), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                Icon(it.glyph.vector, null, Modifier.size(Sizes.icon), tint = mark)
                Text(it.word, style = ruled(MaterialTheme.typography.titleSmall), color = word)
            }
        }
    }
}

/** The die that counted, its picture where the book has one for a die of its sides, and the face it shows. */
@Composable
private fun Kept(kept: Roll.Kept) {
    Row(Modifier.onRule().widthIn(min = Sizes.number), horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2), verticalAlignment = Alignment.CenterVertically) {
        DICE[kept.sides]?.let { Icon(it.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink) }
        Text("${kept.face}", style = ruled(MaterialTheme.typography.titleMedium), color = Palette.ink)
    }
}

/** The pictures of dice, by their sides. */
private val DICE = mapOf(20 to Glyph.D20)

/** What the rolls say before any die is rolled. */
const val NO_ROLLS = "No rolls yet."
