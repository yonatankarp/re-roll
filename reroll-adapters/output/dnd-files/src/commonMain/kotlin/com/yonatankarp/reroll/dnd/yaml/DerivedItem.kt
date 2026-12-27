package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Derived
import com.yonatankarp.reroll.yaml.plugin.Yaml

private const val SEPARATOR = "--"

// What a version is not made of here: the item's keys that change the plain item it is made as, a spell bound into
// it, or versions that build on those before them, and a version's own extra damage. An item or a version writing one
// of them makes no version, so its id stays unknown.
private val NOT_DERIVED = listOf(
    "boundSpell", "evolving", "damageType", "addProperties", "thrown", "hitDamage", "natural20", "sworn", "noStrength",
)

// What a version takes of its own beside its name, rarity and bonuses, where it writes it.
private val OF_THE_VERSION = listOf("abilities", "healing", "activation", "storesSpells", "granted")

// What a magic weapon takes of the item beside its magic, where the item writes it, after the joined forms.
private val OF_A_WEAPON = listOf("abilities", "hitSave", "hitEffects", "breaksConcentration", "vs", "classAbility", "altTypes")

// What no version keeps of the entry it is made from: its id, what it replaces and the entry it plays as.
private val OWN = setOf("id", "replaces", "playsAs")

private val VERSION = Regex("[1-9][0-9]*")

// The +1 of a magic item's name that names its bonus, as "Weapon, +1, +2, or +3" does, and all that follows it.
private val PLUS_ONE = Regex(", \\+1\\b")
private val PLUS_ONE_ON = Regex(", \\+1\\b.*$")

/**
 * The item [id] names, written as its file would write it, when no plugin declares it: one version of a magic item that
 * has several, `<item>--<n>` its nth, counted from 1, as a greater Potion of Healing, and `<item>--<n>--<plain>` that
 * version made as the plain weapon, armour or shield of that name, as a +2 Longsword. An item with no versions is its
 * own first, made as a plain one. The item is found by [written], as the entry playing under its id is written, and
 * the plain one as the first of [ids] of that name whose type the item may be made as: a weapon for a magic weapon,
 * staff or wand, armour or a shield for magic armour; it is made from the item. Null where [id] names no such version.
 */
internal fun derivedItem(id: ContentId, written: (ContentId) -> Yaml.Mapping?, ids: List<ContentId>): Derived? {
    val parts = "$id".split(SEPARATOR)
    if (parts.size !in 2..3 || !VERSION.matches(parts[1])) return null
    val parentId = ContentId.parse(parts[0]) ?: return null
    val parent = written(parentId) ?: return null
    val number = parts[1].toIntOrNull() ?: return null
    val plain = parts.getOrNull(2)
    if (parent.text("type") != "magicItem" || NOT_DERIVED.any { parent[it] != null }) return null
    val variants = parent["variants"] as? Yaml.Sequence
    val version = when {
        variants != null -> variants.items.getOrNull(number - 1) as? Yaml.Mapping ?: return null
        number == 1 && plain != null -> Yaml.Mapping.of(listOfNotNull("name" to parent["name"], parent["bonuses"]?.let { "bonuses" to it }).filterSecond())
        else -> return null
    }
    if (version["hitDamage"] != null) return null
    val made = Version(parent, version)
    val name = made.name ?: return null
    val item = if (plain == null) made.asItem(id, name) else made.asPlain(id, name, plain, written, ids)
    return item?.let { Derived(parentId, it) }
}

/** The [version] of the magic item [parent]. */
private class Version(val parent: Yaml.Mapping, val version: Yaml.Mapping) {
    // A version with a rarity of its own is a version of its own, whose magic is added to the item's.
    private val kept = if (version["rarity"] != null) listOf(version) else emptyList()

    val rarity: Yaml? = version["rarity"] ?: parent["rarity"]

    private val bonus: Yaml.Number? =
        ((version["bonuses"] as? Yaml.Sequence)?.items?.firstOrNull() as? Yaml.Mapping)?.get("amount") as? Yaml.Number

    private val parentName = parent.text("name")

    // Whether the item's name names its bonus, as "Weapon, +1, +2, or +3" does.
    val plus = bonus != null && parentName != null && PLUS_ONE.containsMatchIn(parentName)

    /** Its name: its own, the item's with its bonus, or the item's with its rarity. */
    val name: String? = version.text("name") ?: parentName?.let { item ->
        when {
            plus -> "${item.replace(PLUS_ONE_ON, "")}, +${asWritten(bonus)}"
            else -> (rarity as? Yaml.Text)?.let { "$item (${rarityName(it.text)})" }
        }
    }

    /** The bonuses it has: its own, or none of its own. */
    val own: Yaml? = version["bonuses"]

    /** The item's [key], a list, with the version's added. */
    fun joined(key: String): Yaml.Sequence? {
        val items = listOfNotNull(parent[key]).plus(kept.mapNotNull { it[key] }).flatMap { (it as? Yaml.Sequence)?.items.orEmpty() }
        return if (items.isEmpty()) null else Yaml.Sequence.of(items)
    }

    /** What the item's magic does, the version's added. */
    fun magic(into: MutableMap<String, Yaml>) {
        joined("passives")?.let { into["passives"] = it }
        if (parent["attunement"] == Yaml.TrueOrFalse(true)) into["attunement"] = Yaml.TrueOrFalse(true)
        joined("casts")?.let { into["casts"] = it }
        joined("resources")?.let { into["resources"] = it }
        parent["lastCharge"]?.let { into["lastCharge"] = it }
        joined("activations")?.let { into["activations"] = it }
        parent["granted"]?.let { into["granted"] = it }
        (version["curse"] ?: parent["curse"])?.let { into["curse"] = it }
        parent["attuneBy"]?.let { into["attuneBy"] = it }
    }

    /** The version as a magic item of its own, as a greater Potion of Healing. */
    fun asItem(id: ContentId, name: String): Yaml.Mapping {
        val item = linkedMapOf<String, Yaml>("id" to Yaml.Text("$id"))
        parent.entries.filter { (key) -> key !in OWN }.forEach { (key, value) -> item[key] = value }
        item["name"] = Yaml.Text(name)
        rarity?.let { item["rarity"] = it }
        own?.let { item["bonuses"] = it }
        for (key in OF_THE_VERSION) version[key]?.let { item[key] = it }
        version["hitSave"]?.let { item["hitSave"] = it }
        magic(item)
        item.remove("variants")
        return Yaml.Mapping.of(item.toList())
    }

    /** The version made as the plain item named [slug], as a +2 Longsword, or null when no such plain item plays. */
    fun asPlain(id: ContentId, name: String, slug: String, written: (ContentId) -> Yaml.Mapping?, ids: List<ContentId>): Yaml.Mapping? {
        val types = when (parent.text("category")) {
            "weapon", "staff", "wand" -> setOf("weapon")
            "armor" -> setOf("armor", "shield")
            else -> emptySet()
        }
        val (baseId, base) = ids.filter { "$it".endsWith(":item/$slug") }
            .firstNotNullOfOrNull { other -> written(other)?.takeIf { it.text("type") in types }?.let { other to it } }
            ?: return null
        val baseName = base.text("name") ?: return null
        val named = when {
            plus -> "+${asWritten(bonus)} $baseName"
            name.endsWith(")") -> "${name.dropLast(1)}, $baseName)"
            else -> "$name ($baseName)"
        }
        val item = linkedMapOf<String, Yaml>("id" to Yaml.Text("$id"))
        base.entries.filter { (key) -> key !in OWN && key != "costCp" }.forEach { (key, value) -> item[key] = value }
        item["name"] = Yaml.Text(named)
        val bonuses = own ?: parent["bonuses"]
        when (base.text("type")) {
            "weapon" -> {
                item["baseWeapon"] = Yaml.Text("$baseId")
                bonuses?.let { item["bonuses"] = it }
                magic(item)
                parent["returning"]?.let { item["returning"] = it }
                joined("forms")?.let { item["forms"] = it }
                for (key in OF_A_WEAPON) parent[key]?.let { item[key] = it }
            }
            "armor" -> {
                bonuses?.let { item["bonuses"] = it }
                magic(item)
                parent["anyTraining"]?.let { item["anyTraining"] = it }
            }
            else -> {
                bonuses?.let { item["bonuses"] = it }
                magic(item)
            }
        }
        return Yaml.Mapping.of(item.toList())
    }
}

private fun Yaml.Mapping.text(key: String): String? = (this[key] as? Yaml.Text)?.text

// A bonus as its name writes it: a whole number without a point.
private fun asWritten(number: Yaml.Number?): String {
    val value = number?.value ?: return ""
    return if (value == kotlin.math.floor(value)) "${value.toLong()}" else "$value"
}

// A rarity as a name writes it: "veryRare" as "Very Rare".
private fun rarityName(rarity: String): String =
    rarity.replace(Regex("([A-Z])"), " $1").replaceFirstChar { it.uppercaseChar() }

// The pairs whose value is there.
private fun List<Pair<String, Yaml?>>.filterSecond(): List<Pair<String, Yaml>> = mapNotNull { (key, value) -> value?.let { key to it } }
