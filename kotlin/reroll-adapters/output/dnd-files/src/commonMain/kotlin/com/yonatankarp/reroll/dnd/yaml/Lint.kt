package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml

/** The kinds of effect that only certain lists act on: placed in any other, they do nothing. */
private val READ_ELSEWHERE = setOf(
    "disperse", "reactionAttack", "reactionMove", "randomAction", "rollTable", "escape", "reduceDamage",
    "acAgainstHit", "commandFamiliar", "teleport", "zone", "summon", "counter", "reroll", "rollBonus", "replaceRoll",
    "succeed", "strike", "redirect", "drawAttack", "negateHit", "redirectMiss", "noCritical", "stealSpell",
    "stickWeapon", "slowFall", "split", "swapInitiative", "resistTrigger", "forcedAttack", "moveZone", "weaponAttack",
    "copySpell", "retypeHit",
)

/** The lists of an activation's resolution that are read when it resolves. */
private val RESOLUTION_LISTS = setOf("effects", "onHit", "onMiss", "onFail", "onSuccess")

private val PLACE = Regex("""^\d+$""")

/**
 * What would play wrong in a D&D content [entry] as written, though it loads: each effect of a kind only certain
 * lists act on, placed in a list that never reads it, told with its place in the entry.
 */
fun lintEntry(entry: Yaml): List<String> {
    val found = mutableListOf<String>()
    fun walk(value: Yaml, path: List<String>, owner: String) {
        when (value) {
            is Yaml.Sequence -> value.items.forEachIndexed { place, item -> walk(item, path + "$place", owner) }
            is Yaml.Mapping -> {
                val kind = (value["kind"] as? Yaml.Text)?.text
                if (kind != null && kind in READ_ELSEWHERE && PLACE.matches(path.lastOrNull().orEmpty()) && !isRead(kind, path, owner)) {
                    found += "effect $kind at ${path.joinToString(".")} is never read there"
                }
                value.entries.forEach { (key, child) -> walk(child, path + key, kind ?: owner) }
            }
            is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> Unit
        }
    }
    walk(entry, emptyList(), "")
    return found
}

// Whether an effect of [kind], an item of the list [path] ends in, is acted on there, in something of the [owner] kind.
private fun isRead(kind: String, path: List<String>, owner: String): Boolean {
    val list = path.getOrNull(path.size - 2).orEmpty()
    val holder = path.getOrNull(path.size - 3).orEmpty()
    val riders = owner == "activationRider" || owner == "castRider"
    return (list in RESOLUTION_LISTS && holder == "resolution") ||
        // A shape's effects stand in for its resolution's.
        (list == "effects" && path.getOrNull(path.size - 4) == "shapes") ||
        // A reaction's own, read with its effects.
        list == "selfEffects" ||
        // A rider's, added to the resolution or cast with it.
        (list == "effects" && riders) ||
        // Allies' reactions.
        (list == "effects" && holder == "allies" && (kind == "reactionAttack" || kind == "reactionMove")) ||
        // The bearer's own teleport.
        ((list == "alsoSelf" || (list == "self" && owner == "activationRider")) && kind == "teleport")
}
