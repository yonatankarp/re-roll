package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Polymorphs
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A failed save's form, as Polymorph's: one `polymorph` effect, held with the spell's Concentration, into a stat block
 * of the creature types `forms.types` names, or of any type where it names none, whose challenge rating is no higher
 * than the target's own (`maxCr: target`), keeping its own creature type where it says so (`keep: [type]`), with the
 * form's Hit Points as Temporary Hit Points, the form ending once none are left where it says so (`untilNoTempHp`) and
 * lasting while they are gone otherwise, as True Polymorph's. Any other limit on the forms, any other word kept, any
 * other amount of Temporary Hit Points, or a form that lasts on past the spell or ends otherwise is told, and the spell
 * does not play; so is a form beside another effect.
 */
internal val POLYMORPHS: Reads<Polymorphs> = { value, at, found ->
    val items = when (value) {
        is Yaml.Sequence -> value.items
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> emptyList()
    }
    if (items.size == 1) POLYMORPH(items.single(), "$at.0", found) else null.also { found.notPlayed += NotPlayedYet(at, "onFail") }
}

/** Whether a failed save's effects, [onFail] as written, give a form: any of them is a `polymorph`. */
internal fun givesAForm(onFail: Yaml?): Boolean = when (onFail) {
    is Yaml.Sequence -> onFail.items.any { (it as? Yaml.Mapping)?.get("kind") == Yaml.Text(POLYMORPH_KIND) }
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

private const val POLYMORPH_KIND = "polymorph"

private val POLYMORPH: Reads<Polymorphs> = kinded(mapOf(POLYMORPH_KIND to { polymorph() }), KnownKinds.effects)

private val KEPT = mapOf("type" to Kept.Type)

private fun Keys.polymorph(): Polymorphs? {
    val lasts = required("duration", LASTS)
    val types = optional("forms", FORMS)
    if (!has("forms")) tellWhole("forms")
    val keeps = optional("keep", Values.list(Values.oneOf(KEPT, setOf("mind", "features", "proficiencies", "spells")), atLeastOne = true))
    val ends = optional("untilNoTempHp", Values.trueOrFalse) == true
    val given = optional("tempHp", Values.trueOrFalse) != false
    val other = tells {
        notPlayed("tempHpAmount", "tempHpPlus", "acFloor")
        notPlayedWhenTrue("lasting", "untilIncapacitated")
    }
    val keptWhole = keeps?.size == (written("keep") as? Yaml.Sequence)?.items?.size || !has("keep")
    if (lasts != null && lasts !is Lasts.Concentration) tellAt("duration", "duration")
    if (!given) tellAt("tempHp", "tempHp")
    return types?.takeIf { lasts is Lasts.Concentration && given && keptWhole && !other }?.let { Polymorphs(it, keeps.orEmpty().toSet(), ends) }
}

/**
 * The forms a target may take: stat blocks of the creature types `types` names, or of any type where it names none,
 * of a challenge rating no higher than the target's own (`maxCr: target`). No limit at all (`forms: {}`) is never any
 * form; it, another limit, or forms named another way are told.
 */
private val FORMS: Reads<Set<CreatureType>> = Keys.map {
    val types = optional("types", Values.list(Values.oneOf(Words.creatureTypes), atLeastOne = true))
    // A number caps every form at it whatever the target, as Animal Shapes' 4.
    val capped = if (writtenNumber("maxCr") != null) false.also { notPlayed("maxCr") } else optional("maxCr", Values.oneOf(mapOf("target" to Unit))) != null
    val other = tells { notPlayed("except", "maxSize", "ids", "byLevel", "noFly") }
    if (!capped && !has("maxCr")) tellWhole("maxCr")
    (types ?: emptyList<CreatureType>().takeIf { !has("types") })?.toSet()?.takeIf { capped && !other }
}
