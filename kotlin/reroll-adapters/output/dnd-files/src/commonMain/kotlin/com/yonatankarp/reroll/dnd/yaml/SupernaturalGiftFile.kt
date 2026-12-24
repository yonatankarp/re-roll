package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A supernatural gift read from its file, which a story may grant. Its name, source, page, rules text and how much of
 * it the rules play are checked and not kept. What it does (its passives, activations, resources, spells and free
 * casts, the picks it asks and its beasts) is told: the rules do not play a granted option's workings yet. Its
 * passives, activations, resources, picks and beasts are held to a feature's shapes all the same.
 */
internal fun readSupernaturalGift(item: Yaml): Decoded<SupernaturalGiftEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    val name = required("name", Values.words)
    val source = required("source", Values.words)
    optional("page", Values.whole(least = 1))
    val text = required("text", Values.text)
    optional("automation", Values.oneOf(GLOSSARY_AUTOMATION))
    // What it does is held to a feature's shapes, then told: none of it plays yet.
    optional("passives", Values.checked(PASSIVES))
    optional("activations", Values.checked(Values.list(ACTIVATION)))
    optional("resources", Values.checked(Values.list(USES)))
    optional("choices", Values.checked(Values.list(FEATURE_CHOICE)))
    optional("beasts", Values.list(Values.contentId, atLeastOne = true))
    if (optional("underwater", Values.trueOrFalse) == false) refuse("underwater", Problem.NotOneOf(listOf("true")))
    notPlayed(
        "passives", "activations", "resources", "spells", "freeCast", "castsOnly", "variants", "choices", "beasts",
        "underwater",
    )
    if (id != null && name != null && source != null && text != null) SupernaturalGiftEntry(id, replaces) else null
}
