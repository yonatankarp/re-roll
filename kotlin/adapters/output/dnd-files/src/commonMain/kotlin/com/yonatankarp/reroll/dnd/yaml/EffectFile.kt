package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * One effect of an activation the rules play a part of: healing, healing shared out, one more action, Advantage on the
 * next attack this turn, no moving this turn, or swapping Initiative with an ally. An activation plays the parts it is made of only together.
 */
internal sealed interface Leaf {
    class Heal(val effect: Feature.Activation.Effect) : Leaf

    data object ExtraAction : Leaf

    data object NextAttackAdvantage : Leaf

    data object NoMoving : Leaf

    data object SwapInitiative : Leaf
}

/** An effect of an activation, by its `kind`; any other kind, and an effect with a piece not played, is told. */
internal val EFFECT: Reads<Leaf> = kinded(
    mapOf(
        "heal" to { heal() },
        "extraAction" to { Leaf.ExtraAction },
        "swapInitiative" to { Leaf.SwapInitiative },
        "modifier" to { untilTurnEnds() },
    ),
    KnownKinds.effects,
)

private fun Keys.heal(): Leaf? {
    val amount = required("amount", AMOUNT)
    // Shared out among the creatures it reaches, each up to half its Hit Point maximum.
    val divided = optional("divided", Values.trueOrFalse) == true
    val half = optional("half", Values.trueOrFalse) == true
    notPlayed("creatureTypes", "pool")
    notPlayedWhenTrue("full", "perSlot", "halfMax")
    if (divided != half) tellWhole("heal")
    val effect = amount?.let { if (divided) Feature.Activation.Effect.SharedHeal(it) else Feature.Activation.Effect.Heal(it) }
    return effect?.let(Leaf::Heal)?.takeIf { allPlayed }
}

private val TURN_END = mapOf("turnEnd" to Unit)

private val DURATION: Reads<Unit> = Keys.map {
    notPlayed("concentration", "minutes", "text")
    val until = optional("until", Values.oneOf(TURN_END, setOf("yourNextTurnStart", "yourNextTurnEnd", "itsNextTurnStart", "itsNextTurnEnd", "rest", "longRest")))
    if (!has("until")) tellWhole("duration")
    until?.takeIf { allPlayed }
}

// A modifier until this turn ends: Advantage on the next attack, or no moving.
private fun Keys.untilTurnEnds(): Leaf? {
    val leaf = required("modifier", TURN_MODIFIER)
    // Only until this turn ends is played; an instant or a longer one is told.
    val lasts = when (written("duration")) {
        null -> tellWhole("modifier")
        is Yaml.Mapping -> required("duration", DURATION)
        is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null.also { notPlayed("duration") }
    }
    notPlayed(
        "option", "hpAtMost", "hpAbove", "endsOnDamage", "endsOn", "saveOnDamage", "endSave", "immuneWith", "gone",
        "repeatSave", "whileTempHp", "endsInLight", "untilIncapacitated", "casterIncapacitated", "studyEnds", "choose",
        "pick",
    )
    return leaf?.takeIf { lasts != null && allPlayed }
}

private val TURN_MODIFIER: Reads<Leaf> = kinded(
    mapOf(
        "advantage" to { nextAttack() },
        "actionLimit" to { noMoving() },
    ),
    KnownKinds.modifiers,
)

private fun Keys.nextAttack(): Leaf? {
    required("on", Values.oneOf(mapOf("attacks" to Unit), setOf("saves", "checks", "attacksAgainst")))
    if (optional("once", Values.trueOrFalse) != true) tellWhole("advantage")
    notPlayed("ability", "conditions", "skills", "with")
    notPlayedWhenTrue("magical", "casterOnly", "spellAttacks", "halfMove")
    return Leaf.NextAttackAdvantage.takeIf { allPlayed }
}

private fun Keys.noMoving(): Leaf? {
    optional("speed", Values.oneOf(mapOf("none" to Unit), setOf("half", "double")))
    if (!has("speed")) tellWhole("actionLimit")
    notPlayedWhenTrue(
        "oneAction", "noActions", "noReactions", "noOpportunityAttacks", "noDisengage", "noDash", "oneAttack", "noSpells",
        "noAttacks", "dodgeOnly", "cantripsOnly", "oneThing",
    )
    notPlayed("spellFailure", "speedMax")
    return Leaf.NoMoving.takeIf { allPlayed }
}
