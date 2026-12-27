package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * Where a living [member] of the party stands at a rest: its [hp] of its Hit Point maximum, its [hitDice] and
 * [spellSlots] left, and the [dice] its Hit Dice are, in the order its levels were taken.
 */
data class RestStanding(
    val member: ActorId,
    val hp: Left,
    val hitDice: Left,
    val dice: List<CharacterClass.HitDie>,
    val spellSlots: Left,
) {
    /** How many of something it has [left] of the [most] it can have. */
    data class Left(val left: Int, val most: Int)
}

/**
 * Each living member of the party with a character, the player first, none set apart, as a [rest] finds it: at its start for a Short
 * Rest, whose Hit Dice heal by their rolls as it goes; for a Long Rest, as the same end the rest itself takes leaves it,
 * but for the saves against its diseases, rolled only once it is taken.
 */
fun DndState.restPreview(rest: Rest, rulebook: Rulebook): List<RestStanding> {
    val rested = when (rest) {
        Rest.Short -> this
        Rest.Long -> restFinished(rest, restStart(), this, rulebook).fold(this) { state, occurrence ->
            when (occurrence) {
                is Occurrence.Own -> state.apply(occurrence.event)
                is Occurrence.Told -> state
            }
        }
    }
    val player = listOfNotNull(rested.actors[ActorId.PLAYER])
    return (player + rested.actors.values.filter { it.id != ActorId.PLAYER })
        .filter { it.side == Actor.Side.Party && !it.isDead && it.id !in apart }
        .mapNotNull { it.standing(rulebook) }
}

/** Where this creature stands now: none without a character. */
private fun Actor.standing(rulebook: Rulebook): RestStanding? {
    val build = build ?: return null
    val slots = build.spellSlots
    return RestStanding(
        id,
        RestStanding.Left(hp, maxHp(rulebook)),
        RestStanding.Left(build.hitDice.size - spent[Actor.Resource.HitDice], build.hitDice.size),
        build.hitDice,
        RestStanding.Left(slots.countLeft { spent[Actor.Resource.SpellSlot(it.value)] }, slots.counts.sum()),
    )
}
