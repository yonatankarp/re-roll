package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression

// The weapons, armour and shield of the shipped srd52 equipment YAML (CC-BY).
// Weapon properties nothing reads yet (Heavy, Loading, Two-Handed) are left out.
object SrdEquipment {
    val longsword = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Slashing),
        setOf(Weapon.Property.Versatile),
        null,
    )
    val shortsword = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light),
        null,
    )
    val shortbow = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(80, 320),
    )
    val mace = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Bludgeoning),
        setOf(),
        null,
    )
    val quarterstaff = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Versatile),
        null,
    )
    val dagger = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light, Weapon.Property.Thrown),
        Weapon.Range(20, 60),
    )
    val battleaxe = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Slashing),
        setOf(Weapon.Property.Versatile),
        null,
    )
    val blowgun = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Flat(1, DamageType.Piercing),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(25, 100),
    )
    val club = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Light),
        null,
    )
    val dart = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Thrown),
        Weapon.Range(20, 60),
    )
    val flail = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Bludgeoning),
        setOf(),
        null,
    )
    val glaive = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Slashing),
        setOf(Weapon.Property.Reach),
        null,
    )
    val greataxe = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d12"), DamageType.Slashing),
        setOf(),
        null,
    )
    val greatclub = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Bludgeoning),
        setOf(),
        null,
    )
    val greatsword = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("2d6"), DamageType.Slashing),
        setOf(),
        null,
    )
    val halberd = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Slashing),
        setOf(Weapon.Property.Reach),
        null,
    )
    val handCrossbow = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition, Weapon.Property.Light),
        Weapon.Range(30, 120),
    )
    val handaxe = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Slashing),
        setOf(Weapon.Property.Light, Weapon.Property.Thrown),
        Weapon.Range(20, 60),
    )
    val heavyCrossbow = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(100, 400),
    )
    val javelin = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Thrown),
        Weapon.Range(30, 120),
    )
    val lance = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Piercing),
        setOf(Weapon.Property.Reach),
        null,
    )
    val lightCrossbow = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(80, 320),
    )
    val lightHammer = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Light, Weapon.Property.Thrown),
        Weapon.Range(20, 60),
    )
    val longbow = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(150, 600),
    )
    val maul = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("2d6"), DamageType.Bludgeoning),
        setOf(),
        null,
    )
    val morningstar = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(),
        null,
    )
    val musket = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d12"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(40, 120),
    )
    val pike = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Piercing),
        setOf(Weapon.Property.Reach),
        null,
    )
    val pistol = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d10"), DamageType.Piercing),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(30, 90),
    )
    val rapier = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Finesse),
        null,
    )
    val scimitar = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Slashing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light),
        null,
    )
    val sickle = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Slashing),
        setOf(Weapon.Property.Light),
        null,
    )
    val sling = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Ammunition),
        Weapon.Range(30, 120),
    )
    val spear = Weapon(
        Weapon.Category.Simple,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
        setOf(Weapon.Property.Thrown, Weapon.Property.Versatile),
        Weapon.Range(20, 60),
    )
    val trident = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Thrown, Weapon.Property.Versatile),
        Weapon.Range(20, 60),
    )
    val warPick = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Piercing),
        setOf(Weapon.Property.Versatile),
        null,
    )
    val warhammer = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Bludgeoning),
        setOf(Weapon.Property.Versatile),
        null,
    )
    val whip = Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Slashing),
        setOf(Weapon.Property.Finesse, Weapon.Property.Reach),
        null,
    )
    val chainMail =
        Armor(Armor.Type.Heavy, 16, Armor.Dexterity.Ignored, hampersStealth = true, strength = Ability.Score.of(13))
    val leatherArmor = Armor(Armor.Type.Light, 11, Armor.Dexterity.Added, hampersStealth = false)
    val scaleMail = Armor(Armor.Type.Medium, 14, Armor.Dexterity.AddedUpTo(2), hampersStealth = true)
    val breastplate = Armor(Armor.Type.Medium, 14, Armor.Dexterity.AddedUpTo(2), hampersStealth = false)
    val chainShirt = Armor(Armor.Type.Medium, 13, Armor.Dexterity.AddedUpTo(2), hampersStealth = false)
    val halfPlateArmor = Armor(Armor.Type.Medium, 15, Armor.Dexterity.AddedUpTo(2), hampersStealth = true)
    val hideArmor = Armor(Armor.Type.Medium, 12, Armor.Dexterity.AddedUpTo(2), hampersStealth = false)
    val paddedArmor = Armor(Armor.Type.Light, 11, Armor.Dexterity.Added, hampersStealth = true)
    val plateArmor = Armor(Armor.Type.Heavy, 18, Armor.Dexterity.Ignored, hampersStealth = true)
    val ringMail = Armor(Armor.Type.Heavy, 14, Armor.Dexterity.Ignored, hampersStealth = true)
    val splintArmor = Armor(Armor.Type.Heavy, 17, Armor.Dexterity.Ignored, hampersStealth = true)
    val studdedLeatherArmor = Armor(Armor.Type.Light, 12, Armor.Dexterity.Added, hampersStealth = false)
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
