package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.grid.Light
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// What stands between creatures in a fight, and what a creature can see of another.

/**
 * The feet between two creatures in this fight. One with no square (the map had no room for it) is taken to stand
 * with everyone, 0 feet from all.
 */
internal fun DndState.feetBetween(one: Actor, other: Actor): Int {
    val positions = combat?.placement?.positions.orEmpty()
    val from = positions[one.id] ?: return 0
    val to = positions[other.id] ?: return 0
    return from.feetTo(to)
}

/**
 * The cover [target] has against what [from] aims at it: the ground's, and half from each living creature standing
 * between them. None when either has no square.
 */
internal fun DndState.coverAgainst(from: Actor, target: Actor): Cover {
    val combat = combat ?: return Cover.None
    val positions = combat.placement.positions
    val start = positions[from.id] ?: return Cover.None
    val end = positions[target.id] ?: return Cover.None
    return coverBetween(start, end, setOf(from.id, target.id))
}

/**
 * The cover something on [to] has against what comes from [from]: the ground's, and half from each living creature
 * standing between them other than those [leaving] the count, as the two the line runs between.
 */
internal fun DndState.coverBetween(from: Square, to: Square, leaving: Set<ActorId>): Cover {
    val combat = combat ?: return Cover.None
    val positions = combat.placement.positions
    val between = actors.values.filter { it.id !in leaving && !it.isDead }.mapNotNull { positions[it.id] }.toSet()
    return combat.terrain.cover(from, to, between)
}

/**
 * Whether this creature is Frightened of something it can see. Out of a fight, and for a creature with no square or a
 * fear whose source is not in the run, every fear counts; in a fight, a source counts while it has a square, lives,
 * and is not behind Total Cover from the creature (a fear the creature gave itself always does).
 */
internal fun Actor.frightenedInSight(state: DndState): Boolean = effects.any { effect ->
    if (effect.what != ActiveEffect.What.Has(Condition.Frightened)) return@any false
    val source = state.actors[effect.caster]
    val positions = state.combat?.placement?.positions
    if (positions == null || source == null || positions[id] == null) return@any true
    positions[source.id] != null && !source.isDead && state.coverAgainst(this, source) != Cover.Total
}

/** The light on [square]: Bright Light out of a fight, and on no square at all. */
internal fun DndState.lightAt(square: Square?): Light =
    if (square == null) Light.Bright else combat?.terrain?.light(square) ?: Light.Bright

/**
 * How far it sees without light: its stat block's printed senses, or the farthest Darkvision its features give, as its
 * species' or a drow's lineage's.
 */
internal fun Actor.senses(rulebook: Rulebook): Senses {
    val build = build ?: return statBlock(rulebook).senses()
    val darkvision = build.passives.mapNotNull { it.darkvisionFeet }
    return Senses(darkvision.maxOrNull() ?: 0, 0, 0)
}

/** Where it stands in this fight: null out of one, or with no square. */
internal fun DndState.squareOf(actor: Actor): Square? = combat?.placement?.positions?.get(actor.id)

/** The feet between two squares, 0 when either is missing. */
private fun feet(from: Square?, to: Square?): Int = if (from == null || to == null) 0 else from.feetTo(to)

/**
 * Whether [viewer], standing on [from] (where it stands unless asked of another square), sees [at]: in Bright or Dim
 * Light, and in Darkness only by a sense that reaches it. Being Blinded is asked apart ([blindedTo]).
 */
internal fun DndState.sees(viewer: Actor, at: Square?, rulebook: Rulebook, from: Square? = squareOf(viewer)): Boolean =
    viewer.senses(rulebook).sees(feet(from, at), lightAt(at))

/** Whether [viewer] is Blinded and its Blindsight, if any, doesn't reach [target]. */
internal fun DndState.blindedTo(viewer: Actor, target: Actor, rulebook: Rulebook): Boolean =
    viewer.has(Condition.Blinded) && !viewer.senses(rulebook).blindsightReaches(feetBetween(viewer, target))

/**
 * Whether [target] is Invisible to [viewer]: neither Blindsight nor Truesight reaches it. A creature always sees
 * itself.
 */
internal fun DndState.unseenInvisible(target: Actor, viewer: Actor, rulebook: Rulebook): Boolean =
    target.id != viewer.id && target.has(Condition.Invisible) &&
        !viewer.senses(rulebook).seesInvisibleAt(feetBetween(viewer, target))

/** How far this feature lets it see in the dark; null for any other feature. */
private val Passive.darkvisionFeet: Int?
    get() = when (this) {
        is Passive.Darkvision -> feet
        is Passive.ArmorClassInArmor, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Resistance,
        is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck, is Passive.SneakAttack,
        is Passive.BonusTactics, is Passive.SlotRecovery, is Passive.CheckBonus, is Passive.SlotHealing,
        is Passive.PreparedSpells, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, Passive.MartialTraining,
        -> null
    }
