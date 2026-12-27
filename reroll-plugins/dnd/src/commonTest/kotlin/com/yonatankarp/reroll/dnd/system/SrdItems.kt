package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.treasure.Coins

/**
 * The items the pregens carry and the shipped shop, treasure and loot name, by their ids, as
 * plugins/rules/srd52/equipment lists them, and [catalogue], each one's name, its cost in copper, the potion's
 * healing, the ring's attunement and bonuses, and the kind of Spellcasting Focus the Holy Symbol and the Arcane
 * Focus are.
 */
object SrdItems {
    val longsword = srdItem("longsword")
    val shortsword = srdItem("shortsword")
    val shortbow = srdItem("shortbow")
    val dagger = srdItem("dagger")
    val mace = srdItem("mace")
    val shield = srdItem("shield")
    val chainMail = srdItem("chain-mail")
    val scaleMail = srdItem("scale-mail")
    val holySymbol = srdItem("holy-symbol")
    val arcaneFocus = srdItem("arcane-focus")
    val leatherArmor = srdItem("leather-armor")
    val thievesTools = srdItem("thieves-tools")
    val potionOfHealing = srdItem("potion-of-healing")
    val ringOfProtection = srdItem("ring-of-protection")
    val scrollOfMagicMissile = srdItem("spell-scroll-magic-missile")
    val greatsword = srdItem("greatsword")
    val greataxe = srdItem("greataxe")
    val lightCrossbow = srdItem("light-crossbow")
    val plateArmor = srdItem("plate-armor")
    val studdedLeatherArmor = srdItem("studded-leather-armor")

    /** A Potion of Healing's 2d4 + 2. */
    val potionHealing = Amount(Amount.Rolled(DiceExpression.of("2d4"), null), Formula(2, emptyList(), null))

    val catalogue = mapOf(
        longsword to Item("Longsword", Coins.of(1500), null),
        shortsword to Item("Shortsword", Coins.of(1000), null),
        shortbow to Item("Shortbow", Coins.of(2500), null),
        dagger to Item("Dagger", Coins.of(200), null),
        mace to Item("Mace", Coins.of(500), null),
        shield to Item("Shield", Coins.of(1000), null),
        chainMail to Item("Chain Mail", Coins.of(7500), null),
        scaleMail to Item("Scale Mail", Coins.of(5000), null),
        holySymbol to Item("Holy Symbol", Coins.of(500), null, focus = Item.Focus.Holy),
        arcaneFocus to Item("Arcane Focus", Coins.of(500), null, focus = Item.Focus.Arcane),
        leatherArmor to Item("Leather Armor", Coins.of(1000), null),
        thievesTools to Item("Thieves' Tools", Coins.of(2500), null),
        potionOfHealing to Item("Potion of Healing", Coins.of(5000), potionHealing),
        ringOfProtection to Item(
            "Ring of Protection", null, null, attunement = true,
            bonuses = listOf(Item.Bonus(Item.Bonus.To.ArmorClass, 1), Item.Bonus(Item.Bonus.To.SavingThrows, 1)),
        ),
        scrollOfMagicMissile to Item("Spell Scroll (Magic Missile)", null, null, spell = MAGIC_MISSILE),
        greatsword to Item("Greatsword", Coins.of(5000), null),
        greataxe to Item("Greataxe", Coins.of(3000), null),
        lightCrossbow to Item("Light Crossbow", Coins.of(2500), null),
        plateArmor to Item("Plate Armor", Coins.of(150000), null),
        studdedLeatherArmor to Item("Studded Leather Armor", Coins.of(4500), null),
    )
}

/**
 * The rules with more gear to find than the pregens carry: a greatsword, a greataxe, a light crossbow, plate and studded
 * leather.
 */
val THE_RULES_WITH_MORE_GEAR = DndSystem(
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD),
            SRD_ARMOUR + mapOf(
                SrdItems.plateArmor to SrdEquipment.plateArmor,
                SrdItems.studdedLeatherArmor to SrdEquipment.studdedLeatherArmor,
            ),
            SRD_WEAPONS + mapOf(
                SrdItems.greatsword to SrdEquipment.greatsword,
                SrdItems.greataxe to SrdEquipment.greataxe,
                SrdItems.lightCrossbow to SrdEquipment.lightCrossbow,
            ),
            SRD_SHIELDS,
            SRD_MONSTERS,
            SrdItems.catalogue,
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)
