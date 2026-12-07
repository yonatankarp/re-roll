package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * How a spell is cast in a fight, as the rules play it: the part of the turn it takes, whom it reaches, how it
 * resolves, for darts how many, and whether it spends a spell slot.
 */
internal class Cast(val time: Spell.CastingTime, val aim: Aim, val resolved: SpellResolved, val darts: Int?, val slot: Boolean)

// One part of what casting costs: a part of the turn, or the spell slot.
private enum class CastingCost { Action, BonusAction, Reaction, Slot }

private val CASTING_COSTS = mapOf(
    "action" to CastingCost.Action,
    "bonusAction" to CastingCost.BonusAction,
    "reaction" to CastingCost.Reaction,
    "slot" to CastingCost.Slot,
)

private val TIMES = mapOf(
    CastingCost.Action to Spell.CastingTime.Action,
    CastingCost.BonusAction to Spell.CastingTime.BonusAction,
    CastingCost.Reaction to Spell.CastingTime.Reaction,
)

/**
 * A spell's activation: its cost of one part of the turn and the slot, whom it reaches, how it resolves, and its darts.
 * A Reaction plays as one taken when an attack roll hits the caster; turning another spell aside is told and left off.
 * A spell attack at a touch, a melee spell attack, any other cost or trigger, and every other key, are told, and the
 * spell does not play.
 */
internal val CAST: Reads<Cast> = Keys.map {
    val cost = required("cost", every(CASTING_COST))
    val trigger = optional("trigger", HIT_BY_AN_ATTACK)
    val aim = required("targeting", AIM)
    val resolved = required("resolution", SPELL_RESOLUTION)
    val darts = optional("projectiles", Values.whole(least = 1))
    optional("label", Values.words)
    val other = tells {
        notPlayed(
            "carrying", "minSlot", "whileIn", "afterAction", "beforeAction", "afterBonusAction", "afterCast", "unmoved",
            "bloodied", "oncePerTurn", "withShield", "weaponDie", "withExtraAttack", "weaponDamage", "emptyHanded",
            "withAttack", "endsAffliction", "oneTarget", "transfers", "keepsHidden", "selfEffects", "alsoSelf", "alsoAllies",
            "dismisses", "teleportAfter", "userEffects", "while", "whileAspect", "outOfCombat", "distinct", "minLevel",
            "afterTargets", "afterUse", "anchor", "growsBy", "siphon", "remark", "area", "areas", "shapes", "table",
        )
    }
    val time = cost?.let { parts -> parts.mapNotNull(TIMES::get).singleOrNull() ?: tellAt("cost", "cost") }
    val reacts = time == Spell.CastingTime.Reaction
    when {
        reacts && trigger == null && !has("trigger") -> tellAt("cost", "reaction")
        !reacts && trigger != null -> tellAt("trigger", "trigger")
    }
    // A Reaction is taken when an attack roll hits its caster, and nothing else has a trigger.
    val triggered = if (reacts) trigger != null else !has("trigger")
    // A spell attack at a touch is a melee spell attack, which the rules do not play apart from a ranged one.
    val melee = resolved is SpellResolved.Attack && touches(written("targeting"))
    if (melee) tellAt("targeting.range", "touch")
    if (time != null && aim != null && resolved != null && triggered && !melee && !other) Cast(time, aim, resolved, darts, CastingCost.Slot in cost.orEmpty()) else null
}

private val CASTING_COST: Reads<CastingCost> = { value, at, found ->
    when (value) {
        // A use of a pool, or gold spent.
        is Yaml.Mapping -> Keys.map<CastingCost> {
            notPlayed("resource", "count", "gold")
            null
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            Values.oneOf(CASTING_COSTS)(value, at, found)
    }
}

/**
 * A Reaction's trigger, when it is being hit by an attack roll. Being targeted by a named spell besides is told and left
 * off; any other trigger is told, and nothing is read.
 */
private val HIT_BY_AN_ATTACK: Reads<Unit> = Keys.map {
    val hit = optional("hitByAttack", Values.trueOrFalse) == true
    notPlayed("targetedBySpell")
    val other = tells {
        notPlayed(
            "melee", "spellTargets", "spellCast", "teleports", "afterHit", "forgo", "alsoCompanion", "forgoAdvantage",
            "gainsAdvantage", "fixedRoll", "sneakAttack", "following", "ownTurn", "charge", "dealing", "withFeature", "near",
            "sameRoll", "marked", "replacesHit", "hitOnly", "critical", "onCritical", "allyAttacked", "allyHit", "holding",
            "attacked", "noAdvantage", "damaged", "damagedBy", "before", "bloodied", "ranged", "within", "rolled", "struck",
            "missed", "foeHitsOther", "otherDamaged", "entersReach", "endsMove", "turnStart", "frightened", "ownSave",
            "allySave", "conditions", "endured", "dueledDamages", "turnEnds", "foeAttacks", "bySpell", "concentrationSave",
            "studied", "falls", "inspirationSpent", "hitDamages", "initiative", "commanded",
        )
    }
    if (!hit && !other) tellWhole("trigger")
    Unit.takeIf { hit && !other }
}

// Whether a targeting reaches by touch.
private fun touches(targeting: Yaml?): Boolean = when (targeting) {
    is Yaml.Mapping -> targeting["range"] == Yaml.Text("touch")
    null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}
