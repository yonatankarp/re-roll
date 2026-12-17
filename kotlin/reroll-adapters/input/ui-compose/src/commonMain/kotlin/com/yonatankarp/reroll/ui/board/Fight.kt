package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A fight going on, as [combat] shows it: the turn order, and under it the board, where the fight has one, filling the
 * rest of [modifier]. Its battle map and tokens are drawn from [pictures], those read so far by their paths; a token
 * whose picture is not among them shows its initial. Where it is played by [touched], its squares are never smaller than
 * a fingertip as it opens. Its zoom answers [keys], told under it on a desktop, and a square taken on it goes to [onWalk].
 * A fighter tapped on it is picked ([onPick], none to put the pick away), the one [picked] showing its reach and its
 * cover; the square pointed at, or by touch tapped once, to see where it leads goes to [onPreview], none once it is let go. The [cues] of
 * the last answer play out over the board, unless they are [waiting] for the player's own dice, each told to [onCue] as
 * it begins, until they are put away ([onCuesDone]); until then each fighter stands as it did in the fight [held] before
 * the answer, changing as each cue plays.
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
    onCue: (Cue) -> Unit = {},
    onCuesDone: () -> Unit = {},
) {
    var playing by remember(cues) { mutableIntStateOf(0) }
    // While the cues wait for the player's dice, none has played.
    val fighters = standing(held, combat, cues, if (waiting) NONE_PLAYED else playing)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        TurnOrder(Combat(combat.title, fighters, combat.board, combat.picking), pictures, compact = touched, Modifier.fillMaxWidth())
        combat.board?.let {
            FightBoard(
                it, fighters, pictures, touched, keys, picked, onWalk, onPick, onPreview, Modifier.weight(1f).fillMaxWidth(),
                cues.takeUnless { waiting }.orEmpty(),
                onPlaying = { index ->
                    playing = index
                    onCue(cues[index])
                },
                onCuesDone,
            )
            // Under the board, so it hides none of its squares.
            if (!touched) ZoomKeyHint(Modifier.align(Alignment.End))
        }
    }
}

/** The place of the cue playing while none has begun. */
private const val NONE_PLAYED = -1
