package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon

/** The weapon this gear is, or null for armour, a shield or no gear. */
fun EquipmentEntry.Gear?.wielded(): Weapon? = when (this) {
    is EquipmentEntry.Gear.Wielded -> weapon
    is EquipmentEntry.Gear.Worn, is EquipmentEntry.Gear.Held, null -> null
}

/** The armour this gear is, or null for a weapon, a shield or no gear. */
fun EquipmentEntry.Gear?.worn(): Armor? = when (this) {
    is EquipmentEntry.Gear.Worn -> armor
    is EquipmentEntry.Gear.Wielded, is EquipmentEntry.Gear.Held, null -> null
}

/** The shield this gear is, or null for armour, a weapon or no gear. */
fun EquipmentEntry.Gear?.held(): Shield? = when (this) {
    is EquipmentEntry.Gear.Held -> shield
    is EquipmentEntry.Gear.Worn, is EquipmentEntry.Gear.Wielded, null -> null
}
