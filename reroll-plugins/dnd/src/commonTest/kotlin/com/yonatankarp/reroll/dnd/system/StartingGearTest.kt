package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.srdBackground
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// The best gear a new character can use and afford among every SRD weapon and armour: a melee weapon, a ranged one,
// armour that beats going without, and a shield.
class StartingGearTest {
    private val unarmouredMartial =
        characterClass("test:class/unarmoured", weapons = WeaponTraining(setOf(Weapon.Category.Simple, Weapon.Category.Martial), null))

    private val strong = abilityScores(17, 14, 15, 8, 12, 10)
    private val nimble = abilityScores(8, 17, 14, 10, 13, 12)
    private val veryNimble = abilityScores(8, 20, 10, 10, 10, 10)

    @Test
    fun `a strong fighter takes a battleaxe, a heavy crossbow, chain mail and a shield`() {
        // Given
        val expected = listOf("battleaxe", "heavy-crossbow", "chain-mail", "shield").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(FIGHTER, strong)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a nimble fighter takes a rapier, the finesse weapon its Dexterity hits hardest with`() {
        // Given
        val expected = listOf("rapier", "heavy-crossbow", "chain-mail", "shield").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(FIGHTER, nimble)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a very nimble fighter wears studded leather, which its Dexterity makes better than chain mail`() {
        // Given
        val expected = listOf("rapier", "heavy-crossbow", "studded-leather-armor", "shield").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(FIGHTER, veryNimble)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a strong rogue with no shield takes a two-handed greatclub`() {
        // Given
        val expected = listOf("greatclub", "light-crossbow", "studded-leather-armor").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(ROGUE, strong)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a strong cleric with a shield leaves the greatclub for the first of the one-handed weapons that hit as hard`() {
        // Given
        val expected = listOf("handaxe", "light-crossbow", "scale-mail", "shield").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(CLERIC, strong)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a very nimble cleric wears studded leather over scale mail`() {
        // Given
        val expected = listOf("dagger", "light-crossbow", "studded-leather-armor", "shield").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(CLERIC, veryNimble)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard trained with no armour nor shield takes only weapons`() {
        // Given
        val expected = listOf("dagger", "light-crossbow").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(WIZARD, nimble)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a martial class with no armour nor shield takes a greatsword, whose two dice hit harder than a greataxe's one`() {
        // Given
        val unarmoured = characterClass("test:class/unarmoured", weapons = WeaponTraining(setOf(Weapon.Category.Simple, Weapon.Category.Martial), null))
        val expected = listOf("greatsword", "heavy-crossbow").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(unarmoured, abilityScores(strength = 17, dexterity = 13))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard one point of modifier more nimble than strong takes a dagger, counting its Dexterity twice`() {
        // Given
        val expected = listOf("dagger", "light-crossbow").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(WIZARD, abilityScores(strength = 10, dexterity = 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plate armour found only by the id that names it is never a fighter's, though priced within chain mail's price`() {
        // Given
        val foundPlate = requireNotNull(ContentId.parse("a:item/ward-plate--1--plate-armor"))
        val rulebook = when (
            val result = Rulebook.of(
                listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD),
                EVERY_SRD_ARMOUR + (foundPlate to SrdEquipment.plateArmor),
                EVERY_SRD_WEAPON,
                SRD_SHIELDS,
                SRD_MONSTERS,
                SRD_PRICES + (foundPlate to Item("+1 Plate Armor", Coins.of(7500), null)),
                classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD),
                unlisted = setOf(foundPlate),
            )
        ) {
            is Rulebook.Result.Built -> result.rulebook
            is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
        }
        val expected = listOf("battleaxe", "heavy-crossbow", "chain-mail", "shield").map(::srdItem)

        // When
        val actual = rulebook.startingGear(FIGHTER, strong)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter whose Dexterity is under 13 passes over the heavy crossbow and the longbow for a light crossbow`() {
        // Given
        val expected = listOf("battleaxe", "light-crossbow", "chain-mail", "shield").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(FIGHTER, abilityScores(strength = 15, dexterity = 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a martial class with no shield whose Strength is under 13 passes over every heavy weapon for a battleaxe`() {
        // Given
        val expected = listOf("battleaxe", "heavy-crossbow").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(unarmouredMartial, abilityScores(strength = 12, dexterity = 13))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a martial class with no shield whose Strength is 13 keeps the greatsword`() {
        // Given
        val expected = listOf("greatsword", "light-crossbow").map(::srdItem)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.startingGear(unarmouredMartial, abilityScores(strength = 13, dexterity = 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character too weak and clumsy for every weapon it may take still takes the heavy ones`() {
        // Given
        val heavyOnly = EVERY_SRD_WEAPON.filterValues { Weapon.Property.Heavy in it.properties }
        val rulebook = when (
            val result = Rulebook.of(
                listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD),
                EVERY_SRD_ARMOUR,
                heavyOnly,
                SRD_SHIELDS,
                SRD_MONSTERS,
                SRD_PRICES,
                classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD),
            )
        ) {
            is Rulebook.Result.Built -> result.rulebook
            is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
        }
        val expected = listOf("greatsword", "heavy-crossbow").map(::srdItem)

        // When
        val actual = rulebook.startingGear(unarmouredMartial, abilityScores(strength = 8, dexterity = 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a strong fighter passes over a martial weapon with no price, however hard it hits, for the battleaxe`() {
        // Given
        val rulebook = aRulebookWith(weapons = mapOf(RIFLE to A_RIFLE), items = mapOf(RIFLE to Item("Rifle", null, null)))
        val expected = listOf("battleaxe", "heavy-crossbow", "chain-mail", "shield").map(::srdItem)

        // When
        val actual = rulebook.startingGear(FIGHTER, strong)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a strong fighter takes the same martial weapon once it is priced within chain mail's price`() {
        // Given
        val rulebook = aRulebookWith(weapons = mapOf(RIFLE to A_RIFLE), items = mapOf(RIFLE to Item("Rifle", Coins.of(7500), null)))
        val expected = listOf(RIFLE) + listOf("heavy-crossbow", "chain-mail", "shield").map(::srdItem)

        // When
        val actual = rulebook.startingGear(FIGHTER, strong)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class that names a tool with no price still starts with it`() {
        // Given
        val tool = requireNotNull(ContentId.parse("test:item/priceless-kit"))
        val rulebook = aRulebookWith(items = mapOf(tool to Item("Priceless Kit", null, null)))
        val tinker = characterClass("test:class/tinker", tools = listOf(tool))
        val expected = listOf(tool, srdItem("calligrapher-s-supplies"))

        // When
        val actual = rulebook.startingTools(tinker, ACOLYTE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background that names a tool with no price still gives it`() {
        // Given
        val tool = requireNotNull(ContentId.parse("test:item/priceless-kit"))
        val rulebook = aRulebookWith(items = mapOf(tool to Item("Priceless Kit", null, null)))
        val hermit = Background(srdBackground("hermit"), ACOLYTE.abilities, ACOLYTE.skills, ACOLYTE.feat, tool)
        val expected = listOf(tool)

        // When
        val actual = rulebook.startingTools(FIGHTER, hermit)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter passes over a shield with no price listed before the SRD's for the SRD's shield`() {
        // Given
        val shield = requireNotNull(ContentId.parse("test:item/priceless-shield"))
        val rulebook = aRulebookWith(shields = mapOf(shield to SrdEquipment.shield), items = mapOf(shield to Item("Priceless Shield", null, null)))
        val expected = listOf("battleaxe", "heavy-crossbow", "chain-mail", "shield").map(::srdItem)

        // When
        val actual = rulebook.startingGear(FIGHTER, strong)

        // Then
        assertEquals(expected, actual)
    }

    /** Every SRD weapon, armour and shield at its price, with [weapons] beside them, [shields] before the SRD's, and [items]. */
    private fun aRulebookWith(
        weapons: Map<ContentId, Weapon> = emptyMap(),
        shields: Map<ContentId, Shield> = emptyMap(),
        items: Map<ContentId, Item> = emptyMap(),
    ): Rulebook = when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD),
            EVERY_SRD_ARMOUR,
            EVERY_SRD_WEAPON + weapons,
            shields + SRD_SHIELDS,
            SRD_MONSTERS,
            SRD_PRICES + items,
            classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }
}

private val RIFLE = requireNotNull(ContentId.parse("test:item/rifle"))

/** A martial weapon that hits far harder than any the SRD prints, whose price each test sets. */
private val A_RIFLE = Weapon(
    Weapon.Category.Martial,
    Weapon.BaseDamage.Rolled(DiceExpression.of("6d8"), DamageType.Force),
    emptySet(),
    null,
    Weapon.Mastery.Graze,
)
