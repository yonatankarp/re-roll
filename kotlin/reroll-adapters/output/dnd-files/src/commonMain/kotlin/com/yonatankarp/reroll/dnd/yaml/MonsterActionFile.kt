package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// The nearest an attack reaches, in feet.
private const val NEAREST = 5

/**
 * One action a stat block prints, at its place: the action the rules play of it, or null where it is left out, and
 * whether it is an attack that costs the action, which a Multiattack may make, played or not.
 */
internal class PrintedAction(val played: Monster.Action?, val attackWithTheAction: Boolean)

/**
 * A stat block's action, as the rules play it: an attack that costs the action, at one foe within a number of feet, with
 * its printed bonus to hit and its damage, and nothing on a hit or a miss. Any other action, and one with any piece the
 * rules do not play, is left out, and each piece told. Its name may be anything but empty.
 */
internal val PRINTED_ACTION: Reads<PrintedAction> = Keys.map {
    val name = required("name", ACTION_NAME)
    notPlayed("recharge", "perDay", "shapes", "rolled")
    val attack = required("activation", ATTACK_ACTIVATION)
    val withTheAction = attacksWithTheAction(written("activation"))
    name?.let { PrintedAction(attack?.takeIf { allPlayed }?.let { Monster.Action(name, it) }, withTheAction) }
}

private val ACTION_NAME: Reads<String> = { value, at, found ->
    Values.text(value, at, found)?.let { if (it.isEmpty()) null.also { found.flaws += Flaw(at, Problem.TooShort(1)) } else it }
}

private val ATTACK_ACTIVATION: Reads<Attack> = Keys.map {
    val cost = required("cost", Values.list(COST_PART))
    val reach = required("targeting", REACH)
    val attack = required("resolution", ATTACK)
    notPlayed(
        "trigger", "carrying", "minSlot", "whileIn", "afterAction", "beforeAction", "afterBonusAction", "afterCast",
        "unmoved", "bloodied", "oncePerTurn", "withShield", "weaponDie", "withExtraAttack", "weaponDamage", "emptyHanded",
        "withAttack", "endsAffliction", "oneTarget", "transfers", "keepsHidden", "selfEffects", "alsoSelf", "alsoAllies",
        "dismisses", "teleportAfter", "userEffects", "while", "whileAspect", "outOfCombat", "label", "projectiles",
        "distinct", "minLevel", "afterTargets", "afterUse", "anchor", "growsBy", "siphon", "remark", "area", "areas",
        "shapes", "table",
    )
    // Every attack a stat block prints that the rules play costs the action and nothing else.
    val action = cost?.singleOrNull()?.takeIf { it.turn == Feature.Activation.Cost.Action }
    // A cost of parts each read, other than the action alone, is told as a whole; a part told already says enough.
    if (cost != null && action == null && cost.size == partsOf(written("cost"))) tellAt("cost", "cost")
    val feet = when (reach) {
        is Feature.Activation.Reach.Foe -> reach.feet
        null -> null
        Feature.Activation.Reach.Itself, is Feature.Activation.Reach.Ally, is Feature.Activation.Reach.BloodiedAllies ->
            tellAt("targeting", "targeting")
    }
    if (feet != null && feet < NEAREST) refuse("targeting", Problem.TooSmall(NEAREST))
    if (action != null && feet != null && feet >= NEAREST && attack != null) attack(Attack.Range(feet, normal = null)) else null
}

// An attack roll as a stat block prints it, waiting for how far it reaches.
private val ATTACK: Reads<(Attack.Range) -> Attack> = kinded(
    mapOf(
        "attack" to {
            val bonus = required("attack", ATTACK_ROLL)
            val damage = required("damage", Values.list(DEALT, atLeastOne = true))
            notPlayed(
                "onHit", "onMiss", "onHitSave", "onHitOncePerTurn", "drain", "missDamage", "burst", "natural20",
                "breaksConcentration", "vs", "sworn", "leap",
            )
            if (bonus != null && damage != null && allPlayed) { range -> Attack(bonus, damage, range) } else null
        },
    ),
    KnownKinds.resolutions,
)

// The printed bonus of a weapon attack; one worked out from an ability, and a spell attack, are not played yet.
private val ATTACK_ROLL: Reads<Int> = Keys.map {
    required("type", Values.oneOf(mapOf("weapon" to Unit), setOf("spell")))
    notPlayed("ability")
    val bonus = optional("flatBonus", Values.whole())
    notPlayed("proficient", "itemBonus", "normalRange", "bypassCover", "unarmed", "finesse", "shadowAdvantage")
    if (!has("flatBonus") && !has("ability")) tellWhole("ability")
    bonus?.takeIf { allPlayed }
}

// Whether an action as written is an attack that costs the action alone, read from its activation as it stands.
private fun attacksWithTheAction(activation: Yaml?): Boolean = when (activation) {
    is Yaml.Mapping -> {
        val cost = when (val parts = activation["cost"]) {
            is Yaml.Sequence -> parts.items.singleOrNull()
            null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val kind = when (val resolution = activation["resolution"]) {
            is Yaml.Mapping -> resolution["kind"]
            null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        cost.says("action") && kind.says("attack")
    }
    null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

private fun Yaml?.says(word: String): Boolean = when (this) {
    is Yaml.Text -> text == word
    null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

// How many parts are written in a list, or none where it is no list.
private fun partsOf(written: Yaml?): Int = when (written) {
    is Yaml.Sequence -> written.items.size
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> 0
}
