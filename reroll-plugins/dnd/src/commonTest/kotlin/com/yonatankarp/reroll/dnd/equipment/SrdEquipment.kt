package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression

// The weapons, armour and shield of the shipped srd52 equipment YAML (CC-BY).
// The weapon property nothing reads yet (Loading) is left out.
object SrdEquipment {
    val longsword = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Slashing),
        setOf(Weapon.Property.Versatile),
        null,
        Weapon.Mastery.Sap,
    )
    val shortsword = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light),
        null,
        Weapon.Mastery.Vex,
    )
    val shortbow = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.TwoHanded),
        Weapon.Range(80, 320),
        Weapon.Mastery.Vex,
    )
    val mace = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Bludgeoning),
        setOf(),
        null,
        Weapon.Mastery.Sap,
    )
    val quarterstaff = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Versatile),
        null,
        Weapon.Mastery.Topple,
    )
    val dagger = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light, Weapon.Property.Thrown),
        Weapon.Range(20, 60),
        Weapon.Mastery.Nick,
    )
    val battleaxe = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Slashing),
        setOf(Weapon.Property.Versatile),
        null,
        Weapon.Mastery.Topple,
    )
    val blowgun = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Flat(1, DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.Loading),
        Weapon.Range(25, 100),
        Weapon.Mastery.Vex,
    )
    val club = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Light),
        null,
        Weapon.Mastery.Slow,
    )
    val dart = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Thrown),
        Weapon.Range(20, 60),
        Weapon.Mastery.Vex,
    )
    val flail = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Bludgeoning),
        setOf(),
        null,
        Weapon.Mastery.Sap,
    )
    val glaive = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Slashing),
        setOf(Weapon.Property.Reach, Weapon.Property.Heavy, Weapon.Property.TwoHanded),
        null,
        Weapon.Mastery.Graze,
    )
    val greataxe = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d12"), DamageType.Slashing),
        setOf(Weapon.Property.Heavy, Weapon.Property.TwoHanded),
        null,
        Weapon.Mastery.Cleave,
    )
    val greatclub = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Bludgeoning),
        setOf(Weapon.Property.TwoHanded),
        null,
        Weapon.Mastery.Push,
    )
    val greatsword = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("2d6"), DamageType.Slashing),
        setOf(Weapon.Property.Heavy, Weapon.Property.TwoHanded),
        null,
        Weapon.Mastery.Graze,
    )
    val halberd = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Slashing),
        setOf(Weapon.Property.Reach, Weapon.Property.Heavy, Weapon.Property.TwoHanded),
        null,
        Weapon.Mastery.Cleave,
    )
    val handCrossbow = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.Light, Weapon.Property.Loading),
        Weapon.Range(30, 120),
        Weapon.Mastery.Vex,
    )
    val handaxe = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Slashing),
        setOf(Weapon.Property.Light, Weapon.Property.Thrown),
        Weapon.Range(20, 60),
        Weapon.Mastery.Vex,
    )
    val heavyCrossbow = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.Heavy, Weapon.Property.Loading, Weapon.Property.TwoHanded),
        Weapon.Range(100, 400),
        Weapon.Mastery.Push,
    )
    val javelin = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Thrown),
        Weapon.Range(30, 120),
        Weapon.Mastery.Slow,
    )
    val lance = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Piercing),
        setOf(Weapon.Property.Reach, Weapon.Property.Heavy, Weapon.Property.TwoHanded),
        null,
        Weapon.Mastery.Topple,
    )
    val lightCrossbow = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.Loading, Weapon.Property.TwoHanded),
        Weapon.Range(80, 320),
        Weapon.Mastery.Slow,
    )
    val lightHammer = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Light, Weapon.Property.Thrown),
        Weapon.Range(20, 60),
        Weapon.Mastery.Nick,
    )
    val longbow = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.Heavy, Weapon.Property.TwoHanded),
        Weapon.Range(150, 600),
        Weapon.Mastery.Slow,
    )
    val maul = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("2d6"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Heavy, Weapon.Property.TwoHanded),
        null,
        Weapon.Mastery.Topple,
    )
    val morningstar = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(),
        null,
        Weapon.Mastery.Sap,
    )
    val musket = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d12"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.Loading, Weapon.Property.TwoHanded),
        Weapon.Range(40, 120),
        Weapon.Mastery.Slow,
    )
    val pike = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Piercing),
        setOf(Weapon.Property.Reach, Weapon.Property.Heavy, Weapon.Property.TwoHanded),
        null,
        Weapon.Mastery.Push,
    )
    val pistol = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.Loading),
        Weapon.Range(30, 90),
        Weapon.Mastery.Vex,
    )
    val rapier = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Finesse),
        null,
        Weapon.Mastery.Vex,
    )
    val scimitar = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Slashing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light),
        null,
        Weapon.Mastery.Nick,
    )
    val sickle = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Slashing),
        setOf(Weapon.Property.Light),
        null,
        Weapon.Mastery.Nick,
    )
    val sling = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(30, 120),
        Weapon.Mastery.Slow,
    )
    val spear = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Thrown, Weapon.Property.Versatile),
        Weapon.Range(20, 60),
        Weapon.Mastery.Sap,
    )
    val trident = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Thrown, Weapon.Property.Versatile),
        Weapon.Range(20, 60),
        Weapon.Mastery.Topple,
    )
    val warPick = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Versatile),
        null,
        Weapon.Mastery.Sap,
    )
    val warhammer = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Versatile),
        null,
        Weapon.Mastery.Push,
    )
    val whip = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Slashing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Reach),
        null,
        Weapon.Mastery.Slow,
    )
    val chainMail =
        Armor(Armor.Type.Heavy, 16, Armor.Dexterity.Ignored, hampersStealth = true, strength = Ability.Score.of(13))
    val leatherArmor = Armor(Armor.Type.Light, 11, Armor.Dexterity.Added, hampersStealth = false, strength = null)
    val scaleMail = Armor(Armor.Type.Medium, 14, Armor.Dexterity.AddedUpTo(2), hampersStealth = true, strength = null)
    val breastplate = Armor(Armor.Type.Medium, 14, Armor.Dexterity.AddedUpTo(2), hampersStealth = false, strength = null)
    val chainShirt = Armor(Armor.Type.Medium, 13, Armor.Dexterity.AddedUpTo(2), hampersStealth = false, strength = null)
    val halfPlateArmor = Armor(Armor.Type.Medium, 15, Armor.Dexterity.AddedUpTo(2), hampersStealth = true, strength = null)
    val hideArmor = Armor(Armor.Type.Medium, 12, Armor.Dexterity.AddedUpTo(2), hampersStealth = false, strength = null)
    val paddedArmor = Armor(Armor.Type.Light, 11, Armor.Dexterity.Added, hampersStealth = true, strength = null)
    val plateArmor = Armor(Armor.Type.Heavy, 18, Armor.Dexterity.Ignored, hampersStealth = true, strength = null)
    val ringMail = Armor(Armor.Type.Heavy, 14, Armor.Dexterity.Ignored, hampersStealth = true, strength = null)
    val splintArmor = Armor(Armor.Type.Heavy, 17, Armor.Dexterity.Ignored, hampersStealth = true, strength = null)
    val studdedLeatherArmor = Armor(Armor.Type.Light, 12, Armor.Dexterity.Added, hampersStealth = false, strength = null)
    val shield = Shield(2)

    /** Every weapon, by its name after the plugin, in the order the content lists them. */
    val weapons: Map<String, Weapon> = linkedMapOf(
        "longsword" to longsword,
        "shortsword" to shortsword,
        "shortbow" to shortbow,
        "mace" to mace,
        "quarterstaff" to quarterstaff,
        "dagger" to dagger,
        "battleaxe" to battleaxe,
        "blowgun" to blowgun,
        "club" to club,
        "dart" to dart,
        "flail" to flail,
        "glaive" to glaive,
        "greataxe" to greataxe,
        "greatclub" to greatclub,
        "greatsword" to greatsword,
        "halberd" to halberd,
        "hand-crossbow" to handCrossbow,
        "handaxe" to handaxe,
        "heavy-crossbow" to heavyCrossbow,
        "javelin" to javelin,
        "lance" to lance,
        "light-crossbow" to lightCrossbow,
        "light-hammer" to lightHammer,
        "longbow" to longbow,
        "maul" to maul,
        "morningstar" to morningstar,
        "musket" to musket,
        "pike" to pike,
        "pistol" to pistol,
        "rapier" to rapier,
        "scimitar" to scimitar,
        "sickle" to sickle,
        "sling" to sling,
        "spear" to spear,
        "trident" to trident,
        "war-pick" to warPick,
        "warhammer" to warhammer,
        "whip" to whip,
    )
}
