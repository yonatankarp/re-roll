package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import java.nio.file.Path

/** The adventure a's magic items, each of which may be named in a version of it, and a plain item whose id begins another's. */
val MAGIC_ITEMS = listOf(
    "{ id: 'a:item/healing-draughts', name: Healing Draughts, type: magicItem, category: potion, rarity: varies, text: T, " +
        "variants: [{ name: Healing Draught, rarity: common, healing: { dice: 2d4, bonus: { base: 2 } } }, " +
        "{ name: Healing Draught (greater), rarity: uncommon, healing: { dice: 4d4, bonus: { base: 4 } } }] }",
    "{ id: 'a:item/blade-plus', name: 'Blade, +1, +2, or +3', type: magicItem, category: weapon, rarity: varies, text: T, " +
        "variants: [{ rarity: uncommon, bonuses: [{ to: attack, amount: 1 }, { to: damage, amount: 1 }] }, " +
        "{ rarity: rare, bonuses: [{ to: attack, amount: 2 }, { to: damage, amount: 2 }] }] }",
    "{ id: 'a:item/venom-blade', name: Venom Blade, type: magicItem, category: weapon, rarity: rare, text: T, " +
        "bonuses: [{ to: attack, amount: 1 }, { to: damage, amount: 1 }] }",
    "{ id: 'a:item/ward-mail', name: Ward Mail, type: magicItem, category: armor, rarity: rare, attunement: true, text: T, " +
        "bonuses: [{ to: ac, amount: 1 }] }",
    "{ id: 'a:item/ward-coat', name: Ward Coat, type: magicItem, category: armor, rarity: varies, text: T, " +
        "variants: [{ name: Ward Coat (light), rarity: uncommon, bonuses: [{ to: ac, amount: 1 }] }] }",
    "{ id: 'a:item/plain-charm', name: Plain Charm, type: magicItem, category: wondrousItem, rarity: varies, text: T, " +
        "variants: [{ rarity: uncommon, bonuses: [{ to: savingThrows, amount: 1 }] }] }",
    "{ id: 'a:item/striking-staff', name: Striking Staff, type: magicItem, category: staff, rarity: rare, attunement: true, " +
        "text: T, bonuses: [{ to: attack, amount: 2 }] }",
    "{ id: 'a:item/spell-staff', name: Spell Staff, type: magicItem, category: staff, rarity: rare, text: T, " +
        "boundSpell: { minLevel: 1, maxLevel: 3, as: charges } }",
    "{ id: 'a:item/storm-blade', name: Storm Blade, type: magicItem, category: weapon, rarity: rare, text: T, damageType: lightning }",
    "{ id: 'a:item/blade', name: Blade, type: gear }",
)

/** The adventure a, holding [MAGIC_ITEMS] and then [more], whose one encounter leaves [named] as its loot. */
fun aShelfNaming(vararg named: String, more: List<String> = emptyList()): Path = aShelf(
    mapOf(
        "equipment/m.yaml" to (MAGIC_ITEMS + more).joinToString("") { "- $it\n" },
        "encounters.yaml" to "- { id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior' }], " +
            "loot: { items: [${named.joinToString { "'$it'" }}] } }\n",
    ),
)

/** The item [id] as the adventure a reads it when its encounter's loot names it, beside its own [more] items. */
fun derived(id: String, more: List<String> = emptyList()): EquipmentEntry = when (val read = aShelfNaming(id, more = more).content()) {
    is Content.Read -> listOfNotNull(read.library.entry(requireNotNull(ContentId.parse(id)))).filterIsInstance<EquipmentEntry>().single()
    is Content.Refused -> error("Refused: ${read.issues}")
}

/** The item [id] as D&D reads it written out as [written]. */
fun writtenOut(id: String, written: String): EquipmentEntry = readOf("equipment/w.yaml", id, written)

/** An item as a test compares it: what a merchant and a pack see, the gear it is, and what of it is told as not played. */
data class ItemSeen(
    val name: String,
    val cost: Int?,
    val attunement: Boolean,
    val category: Item.Category?,
    val rarity: Item.Rarity?,
    val bonuses: List<Item.Bonus>,
    val healing: Int?,
    val weapon: WeaponSeen?,
    val armor: ArmorSeen?,
    val shield: Int?,
    val told: List<NotPlayedYet>,
)

val EquipmentEntry.seen: ItemSeen
    get() = ItemSeen(
        item.name, item.cost?.copper, item.attunement, item.category, item.rarity, item.bonuses,
        item.healing?.doubledAverage(ACreature), gear.wielded()?.seen(), gear.worn()?.seen(), gear.held()?.bonus, notPlayed,
    )
