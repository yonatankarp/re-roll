package com.yonatankarp.reroll.dnd.equipment

// The weapon and armour training of the four pregens' classes, transcribed from the shipped srd52 class YAML (CC-BY):
// each class's `weapons`, `martialWeaponProperties` and `armor`.
object SrdTraining {
    val fighterWeapons = WeaponTraining(setOf(Weapon.Category.Simple, Weapon.Category.Martial), null)
    val rogueWeapons = WeaponTraining(
        setOf(Weapon.Category.Simple, Weapon.Category.Martial),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light),
    )
    val clericWeapons = WeaponTraining(setOf(Weapon.Category.Simple), null)
    val wizardWeapons = WeaponTraining(setOf(Weapon.Category.Simple), null)

    val fighterArmor = ArmorTraining(setOf(Armor.Type.Light, Armor.Type.Medium, Armor.Type.Heavy), shields = true)
    val rogueArmor = ArmorTraining(setOf(Armor.Type.Light), shields = false)
    val clericArmor = ArmorTraining(setOf(Armor.Type.Light, Armor.Type.Medium), shields = true)
    val wizardArmor = ArmorTraining(emptySet(), shields = false)
}
