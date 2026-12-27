package com.yonatankarp.reroll.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

/**
 * How far the [cues] of the last answer have played: the one [playing] by its place, [start] to begin with, and how much
 * of its time has gone ([shown], from 0 to 1). The board's tokens read it to move as a cue moves them, and the cues' own
 * drawing to show what it shows.
 */
internal class CuesPlaying(val cues: List<Cue>, start: Int) {
    var playing by mutableIntStateOf(start)
    val shown = Animatable(0f)

    /** The cue playing, none once they are done. */
    val cue: Cue? get() = cues.getOrNull(playing)

    /**
     * How far the token of [fighter], drawn on [square] as [view] places it among [fighters], stands off that square while
     * the cue playing moves it: a fighter walking along its route, a square at a time, standing on its last where the
     * system asks for less motion ([still]); and one striking a blow within reach lunging toward the one it attacks once
     * its die has landed, and back, which less motion leaves out.
     */
    fun shiftOf(fighter: ActorId, square: Combat.Square, fighters: List<Combat.Fighter>, view: Framing.View, still: Boolean): Offset =
        when (val now = cue) {
            is Cue.Moved -> if (now.fighter == fighter && now.route.size > 1) {
                walkedTo(now.route, if (still) 1f else shown.value, view) - view.corner(square)
            } else {
                Offset.Zero
            }
            is Cue.Rolled -> {
                val target = fighters.firstOrNull { it.id == now.at }?.square
                val lunges = when (now.attack?.style) {
                    Cue.Rolled.Attack.Style.Melee -> !still && now.by == fighter && target != null
                    Cue.Rolled.Attack.Style.Ranged, Cue.Rolled.Attack.Style.Spell, null -> false
                }
                if (lunges && target != null) (view.corner(target) - view.corner(square)) * (LUNGE_SHARE * lunge(shown.value)) else Offset.Zero
            }
            is Cue.Hurt, is Cue.Gained, is Cue.Healed, is Cue.Rose, is Cue.Lost, is Cue.Down, is Cue.Began, is Cue.Ended, is Cue.Cast, is Cue.Turned,
            is Cue.Legendary, is Cue.LegendaryResistance, is Cue.Lair, is Cue.Resisted, null,
            -> Offset.Zero
        }

    /**
     * The missile in flight while the cue playing is a shot or a spell attack at one of [fighters], as [view] places
     * them: once the die has landed it flies from the attacker's middle to the target's, speeding up as it goes, an arrow
     * in the old board's 300ms and a spell's bolt to the roll's end; none before it is loosed or after it lands, none for a
     * blow within reach, and none where the system asks for less motion ([still]).
     */
    fun flightOf(fighters: List<Combat.Fighter>, view: Framing.View, still: Boolean): Flight? {
        val now = cue as? Cue.Rolled ?: return null
        val style = now.attack?.style ?: return null
        val share = when (style) {
            Cue.Rolled.Attack.Style.Melee -> return null
            Cue.Rolled.Attack.Style.Ranged -> ARROW_SHARE
            Cue.Rolled.Attack.Style.Spell -> BOLT_SHARE
        }
        val flown = (shown.value - LANDED_SHARE) / share
        if (still || flown < 0f || flown > 1f) return null
        val half = Offset(view.side / 2, view.side / 2)
        val from = fighters.firstOrNull { it.id == now.by }?.square?.let { view.corner(it) + half } ?: return null
        val to = fighters.firstOrNull { it.id == now.at }?.square?.let { view.corner(it) + half } ?: return null
        val way = to - from
        return Flight(style, from + way * EaseIn.transform(flown), atan2(way.y, way.x))
    }

    /** A missile of [style] whose middle is [at], pointing [angle] radians from the board's rightward line. */
    data class Flight(val style: Cue.Rolled.Attack.Style, val at: Offset, val angle: Float)
}

/** Where a token walking [route] stands, as [view] places its corner, with [walked] of its time gone, from 0 to 1. */
internal fun walkedTo(route: List<Combat.Square>, walked: Float, view: Framing.View): Offset {
    val along = walked.coerceIn(0f, 1f) * (route.size - 1)
    val step = along.toInt().coerceAtMost(route.size - 2)
    val from = view.corner(route[step])
    return from + (view.corner(route[step + 1]) - from) * (along - step)
}

/** How far into its lunge a token is, from 0 to 1 and back, with [shown] of the roll's time gone: none until the die has landed. */
private fun lunge(shown: Float): Float =
    if (shown < LANDED_SHARE) 0f else sin(PI.toFloat() * (shown - LANDED_SHARE) / (1f - LANDED_SHARE))

/** How much of a roll's time its die tumbles before it lands, when a blow within reach lunges. */
internal const val LANDED_SHARE = 0.55f

/** How far toward the one it attacks a token lunges, as a share of the way between them. */
private const val LUNGE_SHARE = 0.45f

/** How much of a roll's time an arrow flies: the old board's 300ms of the roll's 900. */
private const val ARROW_SHARE = 1f / 3f

/** How much of a roll's time a spell's bolt flies: the rest of it once the die has landed, the old board's 420ms cut to 405. */
private const val BOLT_SHARE = 1f - LANDED_SHARE
