package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** What an activation does once used, as far as the rules read it: its effects, or damage on a failed save. */
internal sealed interface Resolved {
    class Effects(leaves: List<Leaf>) : Resolved {
        val leaves: List<Leaf> = leaves.toList()
    }

    class Save(val effect: Feature.Activation.Effect.SaveDamage) : Resolved
}

/**
 * An activation's resolution, by its `kind`: effects that simply happen, or a saving throw against the user's spell
 * save DC that deals one damage on a failure and half of it on a success. An attack is not played yet.
 */
internal val RESOLUTION: Reads<Resolved> = kinded(
    mapOf(
        "automatic" to { automatic() },
        "save" to { save() },
    ),
    KnownKinds.resolutions,
)

private fun Keys.automatic(): Resolved? {
    val effects = optional("effects", Values.list(EFFECT)).orEmpty()
    notPlayed("damage", "burst")
    return Resolved.Effects(effects).takeIf { allPlayed }
}

private fun Keys.save(): Resolved? {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", Values.checked(FORMULA))
    // The rules play a save against the user's spell save DC only.
    if (dc != null && !AmountShapes.formulaOfTermAlone(dc, "spellSaveDc")) notPlayed("dc")
    val damage = optional("damage", Values.list(DEALT))
    if (damage?.size != 1) tellWhole("save")
    val half = optional("onSuccessDamage", Values.oneOf(mapOf("half" to Unit), setOf("none", "full")))
    if (half == null && !has("onSuccessDamage")) tellWhole("save")
    notPlayedWhenTrue("advantage", "willing", "heard")
    notPlayed("edges", "hpAtMost", "slayAtMost", "onFail", "onSuccess", "chosen", "damageWithin", "burst", "fissure")
    val dealt = damage?.singleOrNull()
    return if (ability != null && dealt != null && half != null && allPlayed) {
        Resolved.Save(Feature.Activation.Effect.SaveDamage(ability, dealt))
    } else {
        null
    }
}

/** Damage of one type, worked out from the one dealing it; damage of a type picked or changed is not played. */
internal val DEALT: Reads<Damage> = Keys.map {
    val amount = required("amount", AMOUNT)
    val type = optional("type", Values.oneOf(Words.damageTypes))
    notPlayed("types", "hurtDie", "vs", "except", "only", "rolledTypes", "tempHp", "shapeShifted")
    if (!has("type")) tellWhole("damage")
    if (amount != null && type != null && allPlayed) Damage(amount, type) else null
}
