package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.subclass
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell's Material components that have no cost: a character fetches them from a Component Pouch at hand, or casts
// the spell with a Spellcasting Focus at hand of the kind its class casts with, the spell being the class's; the Cleric
// with a Holy Symbol, the Wizard with an Arcane Focus. A spell a class's or its subclass's feature keeps prepared or has
// the character learn is the class's though it is off the class's list (0191, 0293, 0394, 0425). A spell its species
// gives is fetched from a pouch alone.
// Cure Wounds, Magic Missile, Shield and Hellish Rebuke stand in, given a Material component with no cost. The cleric
// stands on 5,5, its ally of 4 Hit Points on 6,5, a goblin warrior on 5,4.

private val POUCH = requireNotNull(ContentId.parse("test:item/pouch"))
private val SYMBOL = requireNotNull(ContentId.parse("test:item/symbol"))
private val ORB = requireNotNull(ContentId.parse("test:item/orb"))
private val RELIQUARY = requireNotNull(ContentId.parse("test:item/reliquary"))
private val ROPE = requireNotNull(ContentId.parse("test:item/rope"))

private val ITEMS = mapOf(
    ROPE to Item("Rope", Coins.of(100), null),
    POUCH to Item("Pouch", Coins.of(2_500), null, componentPouch = true),
    SYMBOL to Item("Symbol", Coins.of(500), null, focus = Item.Focus.Holy),
    ORB to Item("Orb", Coins.of(2_000), null, focus = Item.Focus.Arcane),
    RELIQUARY to Item("Reliquary", Coins.of(500), null, focus = Item.Focus.Holy),
)

private val RULEBOOK: Rulebook = when (
    val result = Rulebook.of(listOf(SRD_CLERIC, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = ITEMS)
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

private val RULES = DndSystem(RULEBOOK)

/** [this] spell with a Material component that has no cost. */
private fun Spell.withAMaterialComponent() = Spell(
    id, level, range, resolves, castingTime, concentration, creatureTypes, seen, material, trigger, takesAHand, ritual,
    onlyBetweenFights, doublesRange, materialComponent = true,
)

private val CURING = CURE_WOUNDS.withAMaterialComponent()

/** Cure Wounds with a Material component worth 300 GP, which the spell consumes, as Revivify's diamond. */
private val CURING_DIAMOND = Spell(
    CURE_WOUNDS.id, CURE_WOUNDS.level, CURE_WOUNDS.range, CURE_WOUNDS.resolves, CURE_WOUNDS.castingTime, CURE_WOUNDS.concentration,
    CURE_WOUNDS.creatureTypes, CURE_WOUNDS.seen, Spell.Material(Coins.of(30_000), Coins.of(30_000)), materialComponent = true,
)

/** [actor] carrying [carried] and nothing else, [stowed] of it in its pack. */
private fun Actor.carrying(carried: List<ContentId>, stowed: List<ContentId> = emptyList()) =
    copy(inventory = Actor.Inventory(carried, stowed))

/** The fight with the cleric knowing [spell], carrying [carried], [stowed] of it in its pack, and no gold. */
private fun theClericKnowing(spell: Spell, carried: List<ContentId>, stowed: List<ContentId> = emptyList()): DndState {
    val cleric = aClericOnlyKnowing(spell, 1, 10).carrying(carried, stowed)
    val fight = anArena(cleric to Square(5, 5), anAlly().copy(hp = 4) to Square(6, 5), aGoblin() to Square(5, 4))
    return DndState(fight.actors.values.toList(), Coins.None, fight.difficulty, fight.combat)
}

/** The cleric knowing [spell] and carrying [carried] beside its hurt ally once the fight is over, with no gold. */
private fun theClericBetweenFights(spell: Spell, carried: List<ContentId>): DndState {
    val fight = theClericKnowing(spell, carried)
    return DndState(fight.actors.values.toList(), Coins.None, fight.difficulty, null)
}

/** An invented domain that keeps [spell] prepared from Cleric level 3. */
private fun aDomainKeeping(spell: Spell) = Subclass(
    Subclass.Id(requireNotNull(ContentId.parse("test:subclass/spark-domain"))), "Spark Domain",
    mapOf(Level.of(3) to listOf(Feature(featureId("spark-domain-spells"), "Spark Domain Spells", listOf(Passive.PreparedSpells(listOf(spell))), null, emptyList()))),
)

/** An invented class casting with a holy symbol, whose own feature at its first level keeps [spell] prepared. */
private fun aClassKeeping(spell: Spell) = characterClass(
    "test:class/sparkler",
    grants = mapOf(Level.of(1) to listOf(Feature(featureId("spark"), "Spark", listOf(Passive.PreparedSpells(listOf(spell))), null, emptyList()))),
    focus = Item.Focus.Holy,
)

/** Whether the cleric knowing [spell] and carrying [carried] has what its Material components ask. */
private fun theClericHasMaterialFor(spell: Spell, vararg carried: ContentId): Boolean {
    val fight = theClericKnowing(spell, carried.toList())
    return fight.hasMaterialFor(fight.actors.getValue(ActorId.PLAYER), spell, RULEBOOK)
}

class FreeMaterialComponentTest {
    @Test
    fun `the cleric with a component pouch or a holy symbol at hand is offered the spell`() {
        // Given
        val rows = mapOf("pouch" to listOf(POUCH), "symbol" to listOf(SYMBOL), "reliquary" to listOf(RELIQUARY))
        val offered = listOf(castingOption(CURE_WOUNDS_KEY, ActorId.PLAYER).id, castingOption(CURE_WOUNDS_KEY, ALLY, looks = "4 HP").id)
        val expected = rows.mapValues { offered }

        // When
        val actual = rows.mapValues { (_, carried) -> theClericKnowing(CURING, carried).spellOffered(CURE_WOUNDS_KEY) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric with neither a pouch nor a focus is not offered the spell`() {
        // Given
        val fight = theClericKnowing(CURING, listOf(ROPE))
        val expected = emptyList<Option.Id>()

        // When
        val actual = fight.spellOffered(CURE_WOUNDS_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric needs nothing for the same spell with no material component`() {
        // Given
        val expected = true

        // When
        val actual = theClericHasMaterialFor(CURE_WOUNDS, ROPE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arcane focus is no focus of the cleric's`() {
        // Given
        val expected = false

        // When
        val actual = theClericHasMaterialFor(CURING, ORB)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a holy symbol or a pouch stowed in the pack is not at hand`() {
        // Given
        val rows = listOf(SYMBOL, POUCH)
        val expected = listOf(false, false)

        // When
        val actual = rows.map { item ->
            val fight = theClericKnowing(CURING, listOf(item), stowed = listOf(item))
            fight.hasMaterialFor(fight.actors.getValue(ActorId.PLAYER), CURING, RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell off the cleric's list learned at a cleric level is the cleric's, cast with its holy symbol`() {
        // Given: Magic Missile, a wizard's spell, learned as a feature's pick from another class's list teaches one
        val missile = MAGIC_MISSILE.withAMaterialComponent()
        val expected = mapOf(SYMBOL to true, ORB to false, POUCH to true)

        // When
        val actual = expected.mapValues { (item, _) -> theClericHasMaterialFor(missile, item) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell learned as a wizard is not cast with a holy symbol, though it is on the cleric's list too`() {
        // Given: a cleric and wizard of a level each, Cure Wounds learned at the Wizard one
        val build = buildOf(abilityScores(13, 10, 14, 15, 15, 8), levels = listOf(level(CLERIC), level(WIZARD, spells(CURING)))).built()
        val hero = thePlayer(SRD_CLERIC).copy(build = build)
        val expected = mapOf(SYMBOL to false, ORB to true)

        // When
        val actual = expected.mapValues { (item, _) -> hero.carrying(listOf(item)).hasFreeMaterialFor(CURING, RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell a class's own feature keeps prepared is cast with the class's focus`() {
        // Given
        val missile = MAGIC_MISSILE.withAMaterialComponent()
        val hero = thePlayer(SRD_CLERIC).copy(build = buildOf(levels = levels(aClassKeeping(missile), 1)).built())
        val expected = mapOf(SYMBOL to true, ORB to false)

        // When
        val actual = expected.mapValues { (item, _) -> hero.carrying(listOf(item)).hasFreeMaterialFor(missile, RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell off the cleric's list its domain keeps prepared is cast with its holy symbol, no other class's focus`() {
        // Given: an invented domain keeping Magic Missile, a wizard's spell, prepared from Cleric level 3
        val missile = MAGIC_MISSILE.withAMaterialComponent()
        val cleric = theClericAt(3, aDomainKeeping(missile))
        val expected = mapOf(SYMBOL to true, ORB to false, POUCH to true, ROPE to false)

        // When
        val actual = expected.mapValues { (item, _) -> cleric.carrying(listOf(item)).hasFreeMaterialFor(missile, RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell one class's domain keeps prepared is not cast with another class's focus`() {
        // Given: a cleric of 3 levels and a wizard of 1 whose domain keeps Hellish Rebuke, on neither class's list
        val rebuke = HELLISH_REBUKE.withAMaterialComponent()
        val levels = levels(CLERIC, 2) + level(CLERIC, subclass(aDomainKeeping(rebuke))) + level(WIZARD)
        val build = buildOf(abilityScores(13, 10, 14, 15, 15, 8), levels = levels).built()
        val hero = thePlayer(SRD_CLERIC).copy(build = build)
        val expected = mapOf(SYMBOL to true, ORB to false)

        // When
        val actual = expected.mapValues { (item, _) -> hero.carrying(listOf(item)).hasFreeMaterialFor(rebuke, RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a holy symbol does not stand in for a costly component of a spell its domain keeps prepared`() {
        // Given
        val costly = Spell(
            MAGIC_MISSILE.id, MAGIC_MISSILE.level, MAGIC_MISSILE.range, MAGIC_MISSILE.resolves,
            material = Spell.Material(Coins.of(30_000), Coins.None), materialComponent = true,
        )
        val cleric = theClericAt(3, aDomainKeeping(costly)).carrying(listOf(SYMBOL))
        val fight = anArena(cleric to Square(5, 5), aGoblin() to Square(5, 4))
        val broke = DndState(fight.actors.values.toList(), Coins.None, fight.difficulty, fight.combat)
        val expected = false

        // When
        val actual = broke.hasMaterialFor(cleric, costly, RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster needs no pouch or focus`() {
        // Given
        val fight = theClericKnowing(CURING, emptyList())
        val goblin = fight.actors.getValue(GOBLIN)
        val expected = true

        // When
        val actual = fight.hasMaterialFor(goblin, CURING, RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without its pouch the wizard casts no shield to turn a hit`() {
        // Given: a hit of 14 on its Armor Class of 12, which Shield's 5 more would turn
        val shield = SHIELD.withAMaterialComponent()
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(shield)).built())
        val expected = listOf(null, Reaction.Cast(SHIELD.id, Spell.Level.of(1)))

        // When
        val actual = listOf(listOf(ROPE), listOf(POUCH)).map { carried ->
            wizard.carrying(carried).wardFor(14, 12, critical = false, RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without its pouch the wizard casts no shield at magic missile`() {
        // Given
        val shield = SHIELD.withAMaterialComponent()
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(shield)).built())
        val carrying = listOf(listOf(ROPE), listOf(POUCH))
        val expected = listOf(null, Reaction.Cast(SHIELD.id, Spell.Level.of(1)))

        // When
        val actual = carrying.map { carried -> wizard.carrying(carried).wardAgainst(MAGIC_MISSILE.id, RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without its pouch the wizard casts no rebuke at the goblin that hurt it`() {
        // Given: the goblin on 5,8 beside the wizard on 5,9, within the rebuke's reach
        val rebuke = HELLISH_REBUKE.withAMaterialComponent()
        val wizard = aWizardOnlyKnowing(rebuke, 1, 20)
        val expected = listOf(null, Reaction.Cast(HELLISH_REBUKE.id, Spell.Level.of(1)))

        // When
        val actual = listOf(listOf(ROPE), listOf(POUCH)).map { carried ->
            val fight = anArena(wizard.carrying(carried) to Square(5, 9), aGoblin() to Square(5, 8))
            fight.strikeBackFor(fight.actors.getValue(ActorId.PLAYER), GOBLIN, RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling wizard casts its class's spell with its arcane focus but fetches its legacy's from a pouch alone`() {
        // Given: Fire Bolt its infernal legacy gives, learned as a wizard too, and Ray of Frost the wizard's alone
        val hero = theHeroMadeBy(
            readyHero(WIZARD),
            "species:${TIEFLING.id}",
            "pick:tiefling-lineage=srd52:feature/tiefling-infernal-legacy", "pick:tiefling-spellcasting=int",
            rules = THE_RULES_WITH_EVERY_SPECIES,
        )
        val wizard = thePlayer(SRD_WIZARD).copy(build = hero.build)
        val rows = listOf(FIRE_BOLT to ORB, RAY_OF_FROST to ORB, FIRE_BOLT to POUCH)
        val expected = listOf(false, true, true)

        // When
        val actual = rows.map { (spell, carried) ->
            wizard.carrying(listOf(carried)).hasFreeMaterialFor(spell.withAMaterialComponent(), RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `neither a component pouch nor a holy symbol stands in for a component with a cost`() {
        // Given
        val rows = listOf(POUCH, SYMBOL)
        val expected = listOf(false, false)

        // When
        val actual = rows.map { theClericHasMaterialFor(CURING_DIAMOND, it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `between fights the cleric casts its healing only with a pouch at hand`() {
        // Given
        val rows = listOf(ROPE, POUCH)
        val expected = listOf(emptyList(), listOf(CURE_WOUNDS.id))

        // When
        val actual = rows.map { carried -> theClericBetweenFights(CURING, listOf(carried)).castsBetweenFights(RULEBOOK).map { it.spell.id } }

        // Then
        assertEquals(expected, actual)
    }
}

/** The ids of the options the decision waited on offers that cast the spell [key] names. */
private fun DndState.spellOffered(key: String): List<Option.Id> =
    checkNotNull(RULES.nextDecision(this)).options.map { it.id }.filter { it.value.startsWith("$key|") }
