package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.rest.longRestLabel
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.SystemResult

// Resting: in a Short Rest the player spends Hit Dice die by die and the other members until healed; either rest
// ends by giving back what it gives.

/**
 * The player's choice in a Short Rest it began, while it has a Hit Die to spend and is hurt, or gear to put on;
 * otherwise the other members spend theirs.
 */
internal fun shortRestStep(start: RestStart, state: DndState, rulebook: Rulebook): SystemResult<DndEvent, DndFrame, DndResume> {
    val player = checkNotNull(state.actors[ActorId.PLAYER]) { "The player has no character" }
    val build = checkNotNull(player.build) { "The player has no character" }
    if (player.id !in start.members) return SystemResult(next = listOf(Next.Run(DndFrame.CompanionsSpend(start))))
    val spent = player.spent[Actor.Resource.HitDice]
    val left = build.level.value - spent
    val maxHp = player.maxHp(rulebook)
    val die = build.hitDice.getOrNull(spent)?.takeIf { player.hp < maxHp }
    val choice = ShortRestChoice(die, player.hasGearToChange(rulebook), start)
    if (choice.die == null && !choice.gear) return SystemResult(next = listOf(Next.Run(DndFrame.CompanionsSpend(start))))
    val asked = Decision(
        "dnd5.5e:shortRest:$left",
        player.id,
        "You rest with ${player.hp} of $maxHp HP and $left Hit Dice left.",
        choice.options,
        choice,
    )
    return SystemResult(next = listOf(Next.Ask(asked)))
}

/** The player's character spends its next Hit Die, if it began the rest, then goes on resting. */
internal fun hitDieSpent(start: RestStart, state: DndState, rulebook: Rulebook, dice: Dice): SystemResult<DndEvent, DndFrame, DndResume> {
    val player = state.actors.getValue(ActorId.PLAYER)
    val build = checkNotNull(player.build) { "The player has no character" }
    if (player.id !in start.members) return SystemResult(next = listOf(Next.Run(DndFrame.ShortRestStep(start))))
    val (rolled, healed) = player.healedByHitDie(build, player.spent[Actor.Resource.HitDice], player.hp, rulebook, dice)
    return SystemResult(events = player.spentHitDie(rolled, healed), next = listOf(Next.Run(DndFrame.ShortRestStep(start))))
}

/**
 * The party's other living characters who began the rest spend their Hit Dice, in the order they were taken, until
 * healed or none is left, one member after another; then the Short Rest ends.
 */
internal fun companionsSpent(start: RestStart, state: DndState, rulebook: Rulebook, dice: Dice): SystemResult<DndEvent, DndFrame, DndResume> {
    val events = state.resting(start)
        .filter { it.id != ActorId.PLAYER }
        .flatMap { member -> member.build?.let { member.spentUntilHealed(it, rulebook, dice) }.orEmpty() }
    return SystemResult(events = events, next = listOf(Next.Run(DndFrame.FinishRest(Rest.Short, start))))
}

/**
 * How each living member of the party with at least 1 Hit Point, which a rest needs to start, begins a rest now: its
 * Hit Points and the Hit Dice it has spent. A member at 0 Hit Points begins none, so gains nothing from it, nor does
 * one [away] from the party, who is not there to rest.
 */
internal fun DndState.restStart(): RestStart = RestStart(
    // shortcut: a Stable member at 0 Hit Points does not regain 1 Hit Point after 1d4 hours, so it sits out every rest
    // until healed; play that regain as hours pass once time out of a fight runs by the hour.
    actors.values.filter { it.side == Actor.Side.Party && !it.isDead && it.hp >= 1 && it.id !in away }
        .associate { it.id to RestStart.Member(it.hp, it.spent[Actor.Resource.HitDice]) },
)

/** The living members of the party who began the rest [start] holds and still have the 1 Hit Point it needs. */
private fun DndState.resting(start: RestStart): List<Actor> =
    actors.values.filter { it.side == Actor.Side.Party && !it.isDead && it.hp >= 1 && it.id in start.members }

/**
 * The [rest], begun as [start] has it, ends for each living member of the party who began it, with what it healed and
 * the Hit Dice it spent over the whole rest and what it gives back, but what a disease keeps of a Long Rest's, its
 * features' uses among them and, after a Short Rest, the slots its features recover, then Heroic Inspiration for each
 * such member a feature gives it to as that rest ends, after a Long Rest an ordeal's penalty 1 less, after a Short Rest a level of Exhaustion less for
 * each such member a feature eases, and the hours it
 * took pass: a Short Rest's hour, a Long Rest's eight, burning out the torches held burning that they outlast. A member who began none, at 0 Hit Points, gains nothing.
 */
internal fun restFinished(rest: Rest, start: RestStart, state: DndState, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val members = state.resting(start)
    val rested = members.map { member ->
        val uses = member.build?.features.orEmpty().mapNotNull { it.uses }
        val recharged = member.statBlockPoolsBack(rest, rulebook).fold(member.spent.afterRest(rest, uses)) { spent, pool ->
            spent.restored(pool, DndEvent.ResourceRestored.Restoring.All)
        }
        val spent = when (rest) {
            Rest.Short -> member.slotsRecovered(recharged, rulebook)
            Rest.Long -> recharged
        }
        val kept = if (rest == Rest.Long) member.keptOfLongRest(rulebook) else Kept(hp = false, exhaustion = false)
        val maxHp = member.maxHp(rulebook)
        val began = start.members.getValue(member.id)
        val hp = if (rest == Rest.Long && !kept.hp) maxHp else member.hp
        val healed = maxOf(0, hp - began.hp)
        val diceSpent = maxOf(0, member.spent[Actor.Resource.HitDice] - began.hitDiceSpent)
        Occurrence.Own(DndEvent.Rested(member.id, rest, maxHp, spent, healed, diceSpent, kept.hp, kept.exhaustion))
    }
    val inspired = members
        .filter { member -> member.passives.any { it == Passive.InspirationAfterRest(rest) } }
        .map { Occurrence.Own(DndEvent.InspirationGranted(it.id)) }
    // Each Long Rest finished takes 1 off an ordeal's penalty, until none is left.
    val eased = members.filter { rest == Rest.Long && it.ordeal > 0 }.map { Occurrence.Own(DndEvent.OrdealChanged(it.id, it.ordeal - 1)) }
    // A feature may ease its bearer's Exhaustion as a Short Rest ends; a Long Rest does so for everyone.
    val rallied = members
        .filter { rest == Rest.Short && it.exhaustion.levels > 0 && Passive.ShortRestEasesExhaustion in it.build?.passives.orEmpty() }
        .map { Occurrence.Own(DndEvent.ExhaustionChanged(it.id, -1)) }
    val burnedOut = state.burnedOut(rest.hours, rulebook).map { Occurrence.Own(it) }
    return rested + inspired + eased + rallied + Occurrence.Own(DndEvent.RestFinished(rest, rest.hours)) + burnedOut
}

/**
 * The [rest] ends as [restFinished] ends it, and after a Long Rest each living member's diseases come a rest nearer to
 * their symptoms or, for a member who began the rest, are fought, one member after another, each as the rest and the
 * members before it left it, then its charged items regain their charges as at dawn ([chargesRegainedAtDawn]), before
 * the hours pass.
 */
internal fun restEnded(rest: Rest, start: RestStart, state: DndState, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val finished = restFinished(rest, start, state, rulebook)
    if (rest != Rest.Long) return finished
    val ended = finished.dropLast(1)
    var after = state.afterOwn(ended)
    val fought = after.actors.keys.flatMap { id ->
        val member = after.actors.getValue(id)
        if (member.side != Actor.Side.Party || member.isDead) return@flatMap emptyList()
        after.diseasesAfterLongRest(id, id in start.members && member.hp >= 1, rulebook, dice).also { after = after.afterOwn(it) }
    }
    return ended + fought + after.chargesRegainedAtDawn(rulebook, dice) + finished.last()
}

/** This creature's Hit Dice spent one by one, from its next, until it is healed or has none left. */
private fun Actor.spentUntilHealed(build: CharacterBuild, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val events = mutableListOf<Occurrence<DndEvent>>()
    var hp = hp
    var spent = spent[Actor.Resource.HitDice]
    while (spent < build.hitDice.size && hp < maxHp(rulebook)) {
        val (rolled, healed) = healedByHitDie(build, spent, hp, rulebook, dice)
        events += spentHitDie(rolled, healed)
        hp += healed
        spent += 1
    }
    return events
}

/**
 * The Hit Die of its level after [spent], rolled, and what it heals this creature at [hp]: the die and its Constitution
 * modifier, at least 1, halved, rounded down, while a disease halves it, and no more than it has room for.
 */
private fun Actor.healedByHitDie(build: CharacterBuild, spent: Int, hp: Int, rulebook: Rulebook, dice: Dice): Pair<DndEvent.DieRolled, Int> {
    val die = checkNotNull(build.hitDice.getOrNull(spent)) { "${id.value} has no Hit Die left" }
    val sides = die.die.sides
    val face = dice.roll(sides)
    val bonus = numbers(rulebook).abilities[Ability.Constitution].modifier
    val rolled = DndEvent.DieRolled(id, DndEvent.DieRolled.What.HitDie, sides, face, bonus, face + bonus)
    val healed = maxOf(1, rolled.total).let { if (halvesHitDice(rulebook)) it / 2 else it }
    return rolled to minOf(healed, maxHp(rulebook) - hp)
}

private fun Actor.spentHitDie(rolled: DndEvent.DieRolled, healed: Int): List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(DndEvent.ResourceSpent(id, Actor.Resource.HitDice, 1)),
    Occurrence.Own(rolled),
    Occurrence.Own(DndEvent.Healed(id, healed)),
)

/**
 * The rests the party can take between a scene's choices, none in a fight: a Short Rest, and a Long Rest, which says
 * how long the party waits first when its last Long Rest ended less than a day ago; each with what it does in small
 * print.
 */
fun DndState.restsBetweenChoices(): List<RestOption<DndEffect>> = if (combat != null) {
    emptyList()
} else {
    listOf(
        RestOption(Option(Option.Id("short"), "Short rest (${Rest.Short.hours} hour)"), DndEffect.ShortRest, "Spend Hit Dice to heal"),
        RestOption(
            Option(Option.Id("long"), longRestLabel(sinceLongRest)),
            DndEffect.LongRest,
            "Restore HP, Hit Dice and spell slots",
        ),
    )
}
