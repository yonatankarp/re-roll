package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A fight going on, as [combat] shows it: its title, the board, where the fight has one, filling the rest of [modifier],
 * with the fighters who have no seat among those [seated], the foes, in a column at its edge, each tagged with its place
 * in the turn order, and under it the [seats] of the party, handed the fighters in the order they act to tag theirs. Its battle map and tokens are drawn from [pictures], those read so far by their paths; a token
 * whose picture is not among them shows its initial. Where it is played by [touched], its squares are never smaller than
 * a fingertip as it opens. Its zoom answers [keys], told under it on a desktop, and a square taken on it goes to [onWalk].
 * A fighter tapped on it is picked ([onPick], none to put the pick away), the one [picked] showing its reach and its
 * cover; the square pointed at, or by touch tapped once, to see where it leads goes to [onPreview], none once it is let go. The [cues] of
 * the last answer play out over the board, unless they are [waiting] for the player's own dice, from the one [playing], or
 * the first where none has begun, each told to [onCue] by its place as it begins, until they are put away ([onCuesDone]);
 * until then each fighter stands as it did in the fight [held] before the answer, changing as each cue plays. The
 * player's [own] token on the board wears its own colour of health. What lies
 * [over] the board, such as the player's dice, is told where its tokens and its zooms stand.
 */
@Composable
fun Fight(
    combat: Combat,
    pictures: Map<PicturePath, ImageBitmap>,
    touched: Boolean,
    keys: ZoomKeys,
    picked: ActorId?,
    onWalk: (Combat.Board.Spot) -> Unit,
    onPick: (ActorId?) -> Unit,
    onPreview: (Combat.Board.Spot?) -> Unit,
    modifier: Modifier = Modifier,
    cues: List<Cue> = emptyList(),
    held: Combat? = null,
    waiting: Boolean = false,
    playing: Int? = null,
    onCue: (Int) -> Unit = {},
    onCuesDone: () -> Unit = {},
    own: ActorId? = null,
    seated: Set<ActorId> = emptySet(),
    seats: @Composable (List<Combat.Fighter>) -> Unit = {},
    over: @Composable BoxScope.(tokens: List<Rect>, controls: List<Rect>) -> Unit = { _, _ -> },
) {
    // While the cues wait for the player's dice, none has played.
    val fighters = standing(held, combat, cues, playing.takeUnless { waiting } ?: NONE_PLAYED)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Text(combat.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
            combat.board?.let {
                FightBoard(
                    it, fighters, pictures, touched, keys, picked, onWalk, onPick, onPreview, Modifier.weight(1f).fillMaxHeight(),
                    cues.takeUnless { waiting }.orEmpty(),
                    from = playing ?: 0,
                    onPlaying = onCue,
                    onCuesDone = onCuesDone,
                    own = own,
                    over = over,
                )
            }
            TurnColumn(fighters, seated, pictures, compact = touched, Modifier.fillMaxHeight())
        }
        // Under the board, so it hides none of its squares.
        if (combat.board != null && !touched) ZoomKeyHint(Modifier.align(Alignment.End))
        seats(fighters)
    }
}

/** The place of the cue playing while none has begun. */
internal const val NONE_PLAYED = -1
