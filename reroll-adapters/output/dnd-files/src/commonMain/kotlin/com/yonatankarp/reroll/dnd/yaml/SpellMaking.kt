package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Attack.OnHit
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.yaml.system.Keys

/** A spell's upcast and cantrip growth, one step or several each, each step marked once something it adds to takes it. */
internal class Steps(private val upcast: List<WrittenStep>, private val cantrip: List<WrittenStep>) {
    private val taken = mutableListOf<WrittenStep>()

    // Steps taken by one amount of their die and left by another.
    private val leftInPart = mutableListOf<WrittenStep>()

    /** The dice of [die] each level of a higher slot adds to every amount of that die, taken, for a levelled spell. */
    fun upcastDice(level: Spell.Level, die: Die): DiceExpression? = dice(upcast.takeUnless { level.isCantrip }, die, parts = NO_PART)

    /**
     * The dice of [die] each level of a higher slot adds to a spell's one damage, taken, for a levelled spell: those
     * added to every amount of that die, and those added to the first damage alone.
     */
    fun upcastDamage(level: Spell.Level, die: Die): DiceExpression? = dice(upcast.takeUnless { level.isCantrip }, die, parts = THE_ONE_DAMAGE)

    /** The targets each level of a higher slot adds, taken, for a levelled spell; none when it adds none. */
    fun upcastTargets(level: Spell.Level): Int = taking<Step.AddTargets>(upcast.takeUnless { level.isCantrip }).sumOf { it.count }

    /** The flat bonus each level of a higher slot adds, taken, for a levelled spell; none when it adds none. */
    fun upcastBonus(level: Spell.Level): Int = taking<Step.AddBonus>(upcast.takeUnless { level.isCantrip }).sumOf { it.bonus }

    /** The beams a cantrip's spell attack adds each time it grows, taken; none when it adds none. */
    fun cantripTargets(level: Spell.Level): Int = taking<Step.AddTargets>(cantrip.takeIf { level.isCantrip }).sumOf { it.count }

    /** Whether a cantrip's range doubles each time it grows, taken where it does. */
    fun cantripDoublesRange(level: Spell.Level): Boolean = taking<Step.DoubleRange>(cantrip.filter { it.step == Step.DoubleRange }.take(1).takeIf { level.isCantrip }).isNotEmpty()

    /** The dice of [die] a cantrip adds to its one damage each time it grows, taken. */
    fun cantripDice(level: Spell.Level, die: Die): DiceExpression? = dice(cantrip.takeIf { level.isCantrip }, die, parts = THE_ONE_DAMAGE)

    /**
     * Tells the dice of [die] a cantrip adds to every amount of that die, which what its hit leaves for later does not
     * gain. shortcut: that damage stays as written at every tier (weaker); upgrade when a hit's later damage grows by tier.
     */
    fun leaveCantripLater(die: Die) {
        leftInPart += cantrip.filter { written -> (written.step as? Step.AddDice)?.let { it.dice.die == die && it.part == null } == true }
    }

    /**
     * Each step written and taken by nothing, as a spell that does not play takes none, or left by an amount it adds
     * to, told at its place as what it adds.
     */
    fun tellUntaken(keys: Keys) =
        (upcast + cantrip).filter { it !in taken || it in leftInPart }.forEach { keys.tellAt(it.at, it.step.word) }

    private fun dice(steps: List<WrittenStep>?, die: Die, parts: Set<Int?>): DiceExpression? =
        taking<Step.AddDice>(steps) { it.dice.die == die && it.part in parts }
            .map { it.dice }.reduceOrNull { all, more -> DiceExpression(all.count + more.count, die) }

    private inline fun <reified S : Step> taking(steps: List<WrittenStep>?, fits: (S) -> Boolean = { true }): List<S> =
        steps.orEmpty().mapNotNull { written -> (written.step as? S)?.takeIf(fits)?.also { taken += written } }

    private companion object {
        /** A step naming no part, which adds to every amount of its die. */
        val NO_PART: Set<Int?> = setOf(null)

        /** What adds to a spell's one damage: a step naming no part, or the first. */
        val THE_ONE_DAMAGE: Set<Int?> = setOf(null, 0)
    }
}

/**
 * The spell [cast] makes, put together with its [level], how long it [lasts] and its [steps], when they fit as the
 * rules play a spell: a spell attack of one or more beams or a save at one foe, a save in a sphere or a damaging save in a
 * cube, a cone or a line from the caster, a save whose failure afflicts in a cube of rough ground
 * round a point ([roughCubeOf]), darts at a foe,
 * or a gift to creatures of a side or the caster, as a light or a darkness it sheds. A levelled spell spends a slot and a cantrip none; healing grows by its own dice with each
 * higher slot; a spell is held with Concentration exactly when what it leaves lasts, and a condition it gives for some
 * minutes lasts no longer than the minutes the spell does. Whatever does not fit is told, and no spell is made. A step
 * nothing takes is left for its reader to tell. A mark [moved] with the Bonus Action, at no
 * slot, to whom the spell reaches, leaving the same mark, moves; any other move is told, and the spell plays without it.
 * Creatures it aims at are ones its caster must see where its targeting says so (`seen`). Its costly [material]
 * components go with it, whether it [takesAHand] and has a [materialComponent], and whether it is cast
 * [onlyBetweenFights]. A second slot its cast spends besides its own goes with it, but on a ritual, a Reaction or a spell
 * attack, whose casts spend one slot, where it is told and no spell is made.
 */
internal fun Keys.spellOf(
    id: Spell.Id,
    level: Spell.Level,
    lasts: Lasts,
    cast: Cast,
    steps: Steps,
    moved: Cast? = null,
    material: Spell.Material? = null,
    takesAHand: Boolean = false,
    materialComponent: Boolean = false,
    ritual: Boolean = false,
    onlyBetweenFights: Boolean = false,
): Spell? {
    val slotted = cast.slot != level.isCantrip
    if (!slotted) tellAt("activation.cost", "slot")
    val resolves = resolutionOf(cast, level, steps)?.let { movedBy(id, it, cast, moved) }
    val minutes = when (lasts) {
        is Lasts.Concentration -> lasts.minutes
        Lasts.Instant, is Lasts.Minutes, is Lasts.Until, Lasts.Described -> null
    }
    val held = minutes?.let { wholeMinutes(it) ?: tellAt("duration.minutes", "minutes") }
    val fits = resolves != null && (minutes == null || held != null) && ((held != null) == lingers(resolves)) &&
        !outlasts(resolves, lasts)
    if (resolves != null && (minutes == null || held != null) && !fits) tellAt("duration", "duration")
    val feet = when (val aim = cast.aim) {
        Aim.Itself -> TOUCH
        is Aim.Creatures -> aim.feet
        is Aim.Area -> aim.feet
        // An area from its caster is offered while a foe stands within its size's feet.
        is Aim.FromItself -> aim.feet
        is Aim.CubeAt -> aim.feet
        is Aim.ChosenInCube -> aim.feet
    }
    val types = (cast.aim as? Aim.Creatures)?.types.orEmpty()
    // A spell attack reaches the foes its attack does, whatever their type, so a limit to some types is told.
    val typed = types.isEmpty() || resolves !is Spell.Resolution.Attack
    if (!typed) tellAt("activation.targeting.creatureTypes", "creatureTypes")
    val seen = when (val aim = cast.aim) {
        is Aim.Creatures -> aim.seen
        is Aim.Area -> aim.seen
        Aim.Itself, is Aim.FromItself, is Aim.CubeAt, is Aim.ChosenInCube -> false
    }
    // A second slot is spent with the spell's own on its turn, so a ritual, a Reaction or a spell attack spending one is told.
    val second = cast.secondSlot
    val secondPaid = when {
        second == null -> true
        ritual -> false.also { tellAt("ritual", "secondSlot") }
        cast.time == Spell.CastingTime.Reaction || resolves is Spell.Resolution.Attack -> false.also { tellAt("activation.cost", "secondSlot") }
        else -> true
    }
    // shortcut: a spell attack that consumes its components is told, as an attack spends no gold; upgrade when one plays.
    if (resolves is Spell.Resolution.Attack && material != null && material.consumes > Coins.None) return tellAt("material.consumedGp", "consumedGp")
    // A range that doubles plays where the creatures it reaches are found by it: a gift's.
    val doubles = resolves is Automatic.Gives && cast.aim is Aim.Creatures && steps.cantripDoublesRange(level)
    return if (resolves != null && fits && slotted && typed && secondPaid) {
        Spell(
            id, level, feet, resolves, cast.time, held, types, seen, material, cast.trigger, takesAHand, ritual, onlyBetweenFights,
            doublesRange = doubles, materialComponent = materialComponent, alsoSpends = second,
        )
    } else {
        null
    }
}

private fun Keys.resolutionOf(cast: Cast, level: Spell.Level, steps: Steps): Spell.Resolution? {
    val oneFoe = when (val aim = cast.aim) {
        is Aim.Creatures -> aim.count == 1 && aim.side == Spell.Side.Foes && aim.kept == null
        Aim.Itself, is Aim.Area, is Aim.FromItself, is Aim.CubeAt, is Aim.ChosenInCube -> false
    }
    // Foes a save strikes, chosen by the caster: one, or several kept together.
    val chosen: Pair<Int, Save.Together?>? = when (val aim = cast.aim) {
        is Aim.Creatures -> aim.kept?.let { aim.count to it } ?: (1 to null).takeIf { oneFoe }
        is Aim.ChosenInCube -> aim.count to Save.Together.InACube(aim.side)
        Aim.Itself, is Aim.Area, is Aim.FromItself, is Aim.CubeAt -> null
    }
    val sphere = when (val aim = cast.aim) {
        is Aim.Area -> Save.Sphere(aim.radius, aim.chosen)
        Aim.Itself, is Aim.Creatures, is Aim.FromItself, is Aim.CubeAt, is Aim.ChosenInCube -> null
    }
    val fromItself = when (val aim = cast.aim) {
        is Aim.FromItself -> aim.area
        Aim.Itself, is Aim.Creatures, is Aim.Area, is Aim.CubeAt, is Aim.ChosenInCube -> null
    }
    val darted = cast.darts != null
    // Only a failed save's ground in a cube round a point plays: any other resolution's area is told.
    if (cast.roughGround && cast.resolved !is SpellResolved.SaveAffliction) return tellAt("activation.area", "area")
    return when (val resolved = cast.resolved) {
        // Darts of a spell attack are its beams, each its own attack roll, and only they grow with a cantrip's tier.
        is SpellResolved.Attack -> when {
            !oneFoe -> misaimed(darted)
            // Only a levelled spell's single attack leaps, as often as the level of its slot.
            resolved.leap != null && (level.isCantrip || darted) -> tellAt("activation.resolution.leap", "leap")
            // A levelled spell's darts grow by the targets a higher slot adds, as Scorching Ray's rays.
            else -> Spell.Resolution.Attack(
                resolved.damage.dice, resolved.damage.type, steps.cantripDice(level, resolved.damage.dice.die),
                steps.upcastDamage(level, resolved.damage.dice.die), resolved.onHit,
                resolved.halvesOnAMiss, cast.darts ?: 1, if (cast.darts != null) steps.cantripTargets(level) else 0,
                resolved.damage.types, resolved.leap, if (cast.darts != null) steps.upcastTargets(level) else 0,
                // What a hit leaves for later grows only by a step that adds to every amount of its die, and by no tier.
                laterUpcast = (resolved.onHit as? OnHit.DamageAtItsTurnEnd)?.let {
                    steps.leaveCantripLater(it.dice.die)
                    steps.upcastDice(level, it.dice.die)
                },
            )
        }
        is SpellResolved.SaveDamage -> if ((chosen != null || sphere != null || fromItself != null) && !darted) {
            val damages = Save.OnFail.Damages(
                resolved.damage.dice, resolved.damage.type, steps.cantripDice(level, resolved.damage.dice.die), resolved.rider,
                steps.upcastDamage(level, resolved.damage.dice.die),
                resolved.halved,
            )
            Save(resolved.ability, damages, sphere ?: fromItself, chosenTargets(chosen, level, steps), chosen?.first ?: 1, chosen?.second)
        } else {
            misaimed(darted)
        }
        is SpellResolved.SaveAffliction -> when (val aim = cast.aim) {
            is Aim.CubeAt -> if (darted) misaimed(true) else roughCubeOf(aim, resolved, cast)?.let { Save(resolved.ability, resolved.afflicts, it) }
            Aim.Itself, is Aim.Creatures, is Aim.Area, is Aim.FromItself, is Aim.ChosenInCube -> when {
                darted -> misaimed(true)
                resolved.roughZone != null -> tellAt("activation.resolution.onFail", "zone")
                cast.roughGround -> tellAt("activation.area", "area")
                chosen != null || sphere != null ->
                    Save(resolved.ability, resolved.afflicts, sphere, chosenTargets(chosen, level, steps), chosen?.first ?: 1, chosen?.second)
                else -> misaimed(false)
            }
        }
        // Rolls modified play on foes the caster chooses, as many as it names, kept together where it says so.
        is SpellResolved.SaveModifier -> when (val aim = cast.aim) {
            is Aim.Creatures -> if (aim.side == Spell.Side.Foes && !darted) {
                Save(resolved.ability, resolved.modifies, moreTargets = steps.upcastTargets(level), targets = aim.count, together = aim.kept)
            } else {
                misaimed(darted)
            }
            Aim.Itself, is Aim.Area, is Aim.FromItself, is Aim.CubeAt, is Aim.ChosenInCube -> misaimed(darted)
        }
        is SpellResolved.SaveCommand -> if (oneFoe && !darted) Save(resolved.ability, resolved.commanded, moreTargets = steps.upcastTargets(level)) else misaimed(darted)
        is SpellResolved.SavePick -> if (oneFoe && !darted) Save(resolved.ability, resolved.picked, moreTargets = steps.upcastTargets(level)) else misaimed(darted)
        is SpellResolved.SaveForm -> if (oneFoe && !darted) Save(resolved.ability, resolved.polymorphs, moreTargets = steps.upcastTargets(level)) else misaimed(darted)
        is SpellResolved.Automatic -> automaticOf(resolved.gives, cast, oneFoe, level, steps)
    }
}

private fun Keys.automaticOf(gift: Gift, cast: Cast, oneFoe: Boolean, level: Spell.Level, steps: Steps): Automatic? {
    val reaches = when (val aim = cast.aim) {
        Aim.Itself -> Spell.Side.Itself to 1
        is Aim.Creatures -> (aim.side to aim.count).takeIf { aim.kept == null }
        is Aim.Area, is Aim.FromItself, is Aim.CubeAt, is Aim.ChosenInCube -> null
    }
    val darts = cast.darts
    return when (gift) {
        is Gift.Darts -> if (oneFoe && darts != null) {
            Automatic.Darts(Spell.Targets.Darts(darts), gift.damage, steps.upcastTargets(level))
        } else {
            misaimed(darts == null)
        }
        // A flat number of Hit Points plays only as a return to life, and the dead are reached only for one.
        is Gift.Revives -> revivalOf(gift, cast.aim, reaches, darts)
        is Gift.Glows -> glowsOf(gift.glows, cast.aim, darts)
        // The dying it makes Stable are its caster's own side.
        Gift.Stabilizes -> if (reaches?.first == Spell.Side.Allies && (cast.aim as? Aim.Creatures)?.diedWithinRounds == null && darts == null) {
            given(gift, reaches.first, Spell.Targets.Creatures(reaches.second), level, steps)
        } else {
            tellAt("activation.targeting", "targeting")
        }
        is Gift.Bonuses, is Gift.Guides, is Gift.Heals, is Gift.Wards, is Gift.Toughens, is Gift.Cures, is Gift.Marks, is Gift.Favors -> if ((cast.aim as? Aim.Creatures)?.diedWithinRounds != null) {
            tellAt("activation.targeting.dead", "dead")
        } else if (reaches != null && darts == null) {
            given(gift, reaches.first, Spell.Targets.Creatures(reaches.second), level, steps)
        } else {
            misaimed(darts != null)
        }
    }
}

// Each dead ally within the rounds of [aim] returned to life with [gift]'s Hit Points; told for any other aim.
private fun Keys.revivalOf(gift: Gift.Revives, aim: Aim, reaches: Pair<Spell.Side, Int>?, darts: Int?): Automatic? {
    val rounds = (aim as? Aim.Creatures)?.diedWithinRounds
    return if (rounds != null && reaches != null && darts == null && gift.hp >= 1) {
        Automatic.Gives(reaches.first, Spell.Targets.Creatures(reaches.second), Automatic.Revival(gift.hp, rounds))
    } else {
        tellAt("activation.resolution.effects", "effects")
    }
}

private fun Keys.given(gift: Gift, side: Spell.Side, targets: Spell.Targets.Creatures, level: Spell.Level, steps: Steps): Automatic? {
    val given = when (gift) {
        is Gift.Heals -> {
            // Healing grows by its own dice with each higher slot.
            val more = steps.upcastDice(level, gift.dice.die)
            more?.let { Automatic.Healing(gift.dice, it) } ?: return tellAt("upcast", "upcast")
        }
        is Gift.Bonuses -> Automatic.Bonuses(gift.bonuses)
        is Gift.Guides -> gift.guidance
        is Gift.Wards -> gift.ward
        is Gift.Toughens -> gift.toughness.copy(upcast = steps.upcastBonus(level))
        is Gift.Cures -> gift.cure
        is Gift.Marks -> gift.mark.copy(upcast = steps.upcastDice(level, gift.mark.dice.die))
        is Gift.Favors -> gift.favor.copy(upcast = steps.upcastDice(level, gift.favor.dice.die))
        Gift.Stabilizes -> Automatic.Stabilize
        is Gift.Darts, is Gift.Revives, is Gift.Glows -> return null
    }
    return Automatic.Gives(side, targets, given, steps.upcastTargets(level))
}

/**
 * A light or a darkness its caster sheds: one aimed at itself, or one spread through an area round a point that does not
 * follow it, from its caster's square. Any other aim is told. shortcut: an area's point is its caster's square, one of
 * the points it may choose, as no point is aimed at; upgrade when a light's point is aimed.
 */
private fun Keys.glowsOf(glows: Automatic.Glows, aim: Aim, darts: Int?): Automatic? {
    val fits = when (aim) {
        Aim.Itself -> true
        is Aim.Area -> !glows.follows
        is Aim.Creatures, is Aim.FromItself, is Aim.CubeAt, is Aim.ChosenInCube -> false
    }
    return if (fits && darts == null) Automatic.Gives(Spell.Side.Itself, Spell.Targets.Creatures(1), glows) else misaimed(darts != null)
}

// Nothing, with the darts told where they are the piece that does not fit, else whom it reaches.

/**
 * The cube of rough ground [aim] makes with [affliction]'s zone and [cast]'s ground: one whose zone reaches half the
 * cube's side round the point aimed at, the same squares. A cube with no zone, no ground or a zone of another size is
 * told.
 */
private fun Keys.roughCubeOf(aim: Aim.CubeAt, affliction: SpellResolved.SaveAffliction, cast: Cast): Save.RoughCube? {
    val zone = affliction.roughZone ?: return tellAt("activation.targeting", "targeting")
    if (!cast.roughGround) return tellAt("activation.resolution.onFail", "zone")
    return if (zone.radius * 2 == aim.side) Save.RoughCube(aim.side) else tellAt("activation.resolution.onFail", "zone")
}

// The targets each level of a higher slot adds to the foes a save strikes, chosen; none for an area.
private fun chosenTargets(chosen: Pair<Int, Save.Together?>?, level: Spell.Level, steps: Steps): Int =
    if (chosen != null) steps.upcastTargets(level) else 0

private fun Keys.misaimed(byDarts: Boolean): Nothing? =
    if (byDarts) tellAt("activation.projectiles", "projectiles") else tellAt("activation.targeting", "targeting")

// Whether what a spell leaves on the creatures it strikes lasts: a condition, dice off rolls or a form from a failed
// save, bonuses, or a ward held.
private fun lingers(resolves: Spell.Resolution): Boolean = when (resolves) {
    is Spell.Resolution.Attack -> false
    is Save -> when (val failed = resolves.onFail) {
        // A condition that lasts so many minutes lasts without Concentration.
        is Save.OnFail.Afflicts -> failed.minutes == null
        is Save.OnFail.Picked -> failed.options.first().minutes == null
        is Save.OnFail.Modifies -> true
        is Save.OnFail.Polymorphs -> true
        is Save.OnFail.Damages, is Save.OnFail.Commanded -> false
    }
    is Automatic -> resolves.lingers
}

// Whether a failed save's condition is written for more minutes than the spell that gives it lasts.
private fun outlasts(resolves: Spell.Resolution, lasts: Lasts): Boolean {
    val spells = (lasts as? Lasts.Minutes)?.minutes ?: return false
    val given = when (val failed = (resolves as? Save)?.onFail) {
        is Save.OnFail.Afflicts -> failed.minutes
        is Save.OnFail.Picked -> failed.options.first().minutes
        is Save.OnFail.Modifies, is Save.OnFail.Polymorphs, is Save.OnFail.Damages, is Save.OnFail.Commanded, null -> null
    }
    return given != null && given > spells
}

// The spell's resolution, its mark moving where [moved] moves it as the cast leaves it; else as it is, the move told.
// Hex's curse moves only on a later turn than its bearer dropped on: the file says so in its words alone, so Hex is known
// by its name, the same in every book that prints it; this is the one place it is named.
private fun Keys.movedBy(id: Spell.Id, resolves: Spell.Resolution, cast: Cast, moved: Cast?): Spell.Resolution {
    if (moved == null) return resolves
    val gives = resolves as? Automatic.Gives
    val mark = gives?.gift as? Automatic.Mark
    val same = ((moved.resolved as? SpellResolved.Automatic)?.gives as? Gift.Marks)?.mark == mark?.copy(upcast = null)
    val fits = mark != null && same && moved.time == Spell.CastingTime.BonusAction && !moved.slot && moved.darts == null && moved.aim == cast.aim
    if (gives == null || mark == null || !fits) return resolves.also { tellAt("lasting", "lasting") }
    return Automatic.Gives(gives.side, gives.targets, mark.copy(moves = true, laterTurn = id.content.name == HEX), gives.moreTargets)
}

private const val HEX = "hex"
