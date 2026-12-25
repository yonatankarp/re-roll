package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Afflicts
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Picked
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Reads

/**
 * A failed save's conditions given as options, each under the `option` its caster picks it by, as Blindness/Deafness's
 * Blinded or Deafened: each option one condition, read as any affliction is ([afflicted]). An option the rules don't
 * play is told where it is and left off; one of more than one condition, or one giving a condition another option gives,
 * is told under its name and left off, and the spell plays with the rest; with none left, or options lasting
 * differently, it does not play. A condition under no option is told, and the spell does not play.
 */
internal val PICKED: Reads<Picked> = { value, at, found ->
    val items = when (value) {
        is Yaml.Sequence -> value.items
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> emptyList()
    }
    val pieces = items.mapIndexed { place, item -> optionOf(item) to PICKED_PIECE(item, "$at.$place", found) }
    val unlabelled = pieces.any { (label, _) -> label == null }
    if (unlabelled) found.notPlayed += NotPlayedYet(at, "option")
    val options = mutableListOf<Afflicts>()
    pieces.mapNotNull { (label, _) -> label }.distinct().forEach { label ->
        val labelled = pieces.filter { (other, _) -> other == label }.map { (_, piece) -> piece }
        val piece = labelled.singleOrNull()
        // A piece not read is told where it is; one the rules read but can't give alone, or a condition offered twice, by its name.
        val fits = piece != null && piece.endsWith == null && !piece.cantStand && options.none { it.conditions.single() == piece.condition }
        if (piece != null && fits) options += alone(piece) else if (labelled.size > 1 || piece != null) found.notPlayed += NotPlayedYet(at, label)
    }
    val distinct = options.toList()
    val alike = distinct.all { it.minutes == distinct.firstOrNull()?.minutes }
    if (!alike) found.notPlayed += NotPlayedYet(at, "duration")
    distinct.takeIf { it.isNotEmpty() && !unlabelled && alike }?.let(::Picked)
}

/** Whether a failed save's effects, [onFail] as written, are conditions to pick from: each gives a condition, some under an option. */
internal fun givesConditions(onFail: Yaml?): Boolean = when (onFail) {
    is Yaml.Sequence -> onFail.items.any { optionOf(it) != null } && onFail.items.all { kindOf(it) == "applyCondition" }
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

private val PICKED_PIECE: Reads<Afflicted> = kinded(mapOf("applyCondition" to { afflicted(picked = true) }), KnownKinds.effects)

// One condition given alone, held and ended as its piece says.
private fun alone(piece: Afflicted): Afflicts = Afflicts(
    listOf(piece.condition), piece.worse, piece.endsOnDamage, piece.shaken, piece.savesOnDamage, piece.breaksFree,
    piece.immuneWith?.let { mapOf(piece.condition to it) }.orEmpty(), minutes = piece.minutes,
)

private fun optionOf(item: Yaml): String? = textOf(item, "option")

private fun kindOf(item: Yaml): String? = textOf(item, "kind")

private fun textOf(item: Yaml, key: String): String? {
    val written = when (item) {
        is Yaml.Mapping -> item[key]
        is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
    return when (written) {
        is Yaml.Text -> written.text
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
}
