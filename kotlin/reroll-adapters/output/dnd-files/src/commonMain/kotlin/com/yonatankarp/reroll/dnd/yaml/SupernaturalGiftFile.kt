package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A supernatural gift read from its file, which a story may grant. Its name, source, page, rules text and how much of
 * it the rules play are checked and not kept. What it does (its passives, activations, resources, spells and free
 * casts, the picks it asks and its beasts) is told: the rules do not play a granted option's workings yet.
 */
internal fun readSupernaturalGift(item: Yaml): Decoded<SupernaturalGiftEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    val name = required("name", Values.words)
    val source = required("source", Values.words)
    optional("page", Values.whole(least = 1))
    val text = required("text", Values.text)
    optional("automation", Values.oneOf(GLOSSARY_AUTOMATION))
    notPlayed(
        "passives", "activations", "resources", "spells", "freeCast", "castsOnly", "variants", "choices", "beasts",
        "underwater",
    )
    if (id != null && name != null && source != null && text != null) SupernaturalGiftEntry(id, replaces) else null
}
