package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A disease read from its file: the kinds of creature that catch it and the species immune to it, the save that keeps
 * one from catching it, the Long Rests its symptoms take or the dice rolled for them, its symptoms and the save that fights it off. Its name,
 * source, page, rules text and how much of it the rules play are checked and not kept. The magic that cures it is told:
 * the rules do not play a spell ending a disease yet. An older edition's disease that reprints another is reference
 * text: told whole, by its reprint, and not played, since the game plays the edition it reprints in.
 */
internal fun readDisease(item: Yaml): Decoded<DndEntry> = Keys.entry(item) {
    if (has("reprint")) {
        val (id, replaces, library) = base()
        leaveTheRest()
        return@entry id?.let {
            tellWhole("reprint")
            UnplayedEntry(it, replaces, library)
        }
    }
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val source = required("source", Values.words)
    optional("page", Values.whole(least = 1))
    val text = required("text", Values.text)
    optional("automation", Values.oneOf(GLOSSARY_AUTOMATION))
    val catchers = optional("creatureTypes", Values.list(Values.oneOf(Words.creatureTypes)))
    val immune = optional("immuneSpecies", Values.list(Values.words)) ?: emptyList<String>().takeUnless { has("immuneSpecies") }
    val caught = optional("catch", DISEASE_SAVE)
    val onsetDice = optional("onsetDice", DICE)
    val onset = optional("onsetRests", Values.whole(least = 0)) ?: 0.takeUnless { has("onsetRests") }
    val symptoms = optional("symptoms", SYMPTOMS) ?: Disease.Symptoms().takeUnless { has("symptoms") }
    val fight = optional("fight", FIGHT)
    notPlayedWhenTrue("cureSpells")
    val wellWritten = (catchers != null || !has("creatureTypes")) && (caught != null || !has("catch")) &&
        (fight != null || !has("fight")) && (onsetDice != null || !has("onsetDice"))
    if (id != null && name != null && source != null && text != null && immune != null && onset != null &&
        symptoms != null && wellWritten
    ) {
        DiseaseEntry(id, replaces, library, name, Disease(id, catchers?.toSet(), immune.toSet(), caught, onset, symptoms, fight, onsetDice))
    } else {
        null
    }
}

/** A saving throw against a disease: its ability and DC. */
internal val DISEASE_SAVE: Reads<Disease.Save> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", difficulty)
    if (ability != null && dc != null) Disease.Save(ability, dc) else null
}

/**
 * What sets in: the levels of Exhaustion, none unless written, and whether it holds them until cured, Blindness, halved
 * Hit Point Dice, a Long Rest that heals nothing and one that takes no Exhaustion away, and fits of laughter. A growing
 * penalty to sight is told.
 */
private val SYMPTOMS: Reads<Disease.Symptoms> = Keys.map {
    val exhaustion = optional("exhaustion", Values.whole(least = 0)) ?: 0.takeUnless { has("exhaustion") }
    val blinded = flag("blinded")
    val halfHitDice = flag("halfHitDice")
    val holds = flag("holdsExhaustion")
    val noRestHealing = flag("noRestHealing")
    val keepExhaustion = flag("keepExhaustion")
    val laughter = optional("laughter", LAUGHTER)
    notPlayed("sightPenalty")
    if (exhaustion != null && blinded != null && halfHitDice != null && holds != null && noRestHealing != null &&
        keepExhaustion != null && (laughter != null || !has("laughter"))
    ) {
        Disease.Symptoms(exhaustion, blinded, halfHitDice, holds, noRestHealing, keepExhaustion, laughter)
    } else {
        null
    }
}

/** A fit of laughter: its save's ability and DC, and the damage it deals, dice of a type. */
private val LAUGHTER: Reads<Disease.Laughter> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", difficulty)
    val damage = required("damage", DICE_DAMAGE)
    if (ability != null && dc != null && damage != null) Disease.Laughter(Disease.Save(ability, dc), damage.dice, damage.type) else null
}

/**
 * The save after each Long Rest, and what comes of it: Exhaustion on a failure, one level less on a success, and the
 * successes, in a row or not, or the Exhaustion gone, that cure it. A DC lowered by each success is told.
 */
private val FIGHT: Reads<Disease.Fight> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", difficulty)
    val failExhaustion = flag("failExhaustion")
    val successLessens = flag("successLessens")
    val cureAt = optional("cureAt", Values.whole(least = 1))
    val streak = flag("streak")
    val cureAtZero = flag("cureAtZero")
    notPlayed("dcDrop")
    if (ability != null && dc != null && failExhaustion != null && successLessens != null && streak != null &&
        cureAtZero != null && (cureAt != null || !has("cureAt"))
    ) {
        Disease.Fight(Disease.Save(ability, dc), failExhaustion, successLessens, cureAt, streak, cureAtZero)
    } else {
        null
    }
}

/** A key written only as true: false when it is not written, and refused when written false. */
private fun Keys.flag(key: String): Boolean? = when (optional(key, Values.trueOrFalse)) {
    true -> true
    false -> refuse(key, Problem.InvalidInput)
    null -> false.takeUnless { has(key) }
}
