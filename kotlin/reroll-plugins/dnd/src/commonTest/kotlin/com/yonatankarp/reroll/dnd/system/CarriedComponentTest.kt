package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A costly Material component the caster carries: an item the spell names, at hand and priced at the components' worth
// or more, is the component, so the spell is cast whatever the party's gold; one the spell consumes is used up. Cure
// Wounds stands in, given components of 5 GP that a symbol of 5 GP is (kept, as Bless's Holy Symbol) or a gem of 300 GP
// (consumed). The cleric stands on 5,5, its ally of 4 Hit Points on 6,5, a goblin warrior on 5,4.

private val SYMBOL = srdItem("holy-symbol")
private val GEM = requireNotNull(ContentId.parse("test:item/gem"))
private val PAINTED = requireNotNull(ContentId.parse("test:item/painted-symbol"))
private val TRINKET = requireNotNull(ContentId.parse("test:item/trinket"))
private val SECOND_GEM = requireNotNull(ContentId.parse("test:item/second-gem"))
private val UNPRICED = requireNotNull(ContentId.parse("test:item/unpriced"))

private val ITEMS = mapOf(
    SYMBOL to Item("Symbol", Coins.of(500), null),
    GEM to Item("Gem", Coins.of(30_000), null),
    PAINTED to Item("Painted symbol", Coins.of(499), null),
    TRINKET to Item("Trinket", Coins.of(10_000), null),
    SECOND_GEM to Item("Second gem", Coins.of(30_000), null),
    UNPRICED to Item("Unpriced symbol", null, null),
)

private val RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = ITEMS,
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

private val RULES = DndSystem(RULEBOOK)

private val KEPT = Spell.Material(Coins.of(500), items = setOf(SYMBOL, PAINTED))
private val CONSUMED = Spell.Material(Coins.of(30_000), Coins.of(30_000), setOf(GEM))

private fun Spell.withMaterial(material: Spell.Material) = Spell(id, level, range, resolves, castingTime, concentration, creatureTypes, seen, material)

/** The cleric knowing Cure Wounds with [material], carrying [carried] beside its gear, [stowed] of it in its pack, the party holding [gold]. */
private fun theClericCarrying(
    material: Spell.Material,
    carried: List<ContentId>,
    gold: Coins = Coins.None,
    stowed: List<ContentId> = emptyList(),
): DndState {
    val cleric = aClericOnlyKnowing(CURE_WOUNDS.withMaterial(material), 1, 10)
    val carrying = cleric.copy(inventory = Actor.Inventory(cleric.inventory.items + carried, cleric.inventory.stowed + stowed))
    val fight = anArena(carrying to Square(5, 5), anAlly().copy(hp = 4) to Square(6, 5), aGoblin() to Square(5, 4))
    return DndState(fight.actors.values.toList(), gold, fight.difficulty, fight.combat)
}

/** The damage a round the cleric knowing only [spell], carrying [carried], its party holding [gold], is likely to deal. */
private fun threatOfTheClericKnowing(spell: Spell, carried: List<ContentId>, gold: Coins): Double {
    val cleric = aClericOnlyKnowing(spell, 1, 10).let { it.copy(inventory = Actor.Inventory(it.inventory.items + carried, it.inventory.stowed)) }
    val fight = anArena(cleric to Square(5, 5), aGoblin() to Square(5, 4))
    return DndState(fight.actors.values.toList(), gold, fight.difficulty, fight.combat).threat(cleric, RULEBOOK)
}

private fun DndState.healingOffered(): List<Option.Id> =
    checkNotNull(RULES.nextDecision(this)).options.map { it.id }.filter { it.value.startsWith("$CURE_WOUNDS_KEY|") }

private fun Played.paid(): List<DndEvent> =
    events.mapNotNull { (it as? Occurrence.Own)?.event }.filter { it is DndEvent.GoldSpent || it is DndEvent.ItemUsed }

class CarriedComponentTest {
    @Test
    fun `the cleric carrying the symbol is offered the spell with no gold`() {
        // Given
        val fight = theClericCarrying(KEPT, listOf(SYMBOL))
        val expected = listOf(castingOption(CURE_WOUNDS_KEY, ActorId.PLAYER).id, castingOption(CURE_WOUNDS_KEY, ALLY, looks = "4 HP").id)

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a symbol priced a copper under the components' worth is not the component`() {
        // Given
        val fight = theClericCarrying(KEPT, listOf(PAINTED))

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `an item the spell does not name is not the component however costly`() {
        // Given
        val fight = theClericCarrying(KEPT, listOf(TRINKET))

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a symbol stowed in the pack is not at hand`() {
        // Given
        val fight = theClericCarrying(KEPT, listOf(SYMBOL), stowed = listOf(SYMBOL))

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `casting with the symbol kept costs nothing`() {
        // Given
        val fight = theClericCarrying(KEPT, listOf(SYMBOL), gold = Coins.of(700))
        val expected = emptyList<DndEvent>() to Coins.of(700)

        // When
        val played = fight.played(castingAt(CURE_WOUNDS.id, ALLY), 4, 4, rules = RULES)
        val actual = played.paid() to played.state.gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a carried gem the spell consumes is used up and the gold kept`() {
        // Given
        val fight = theClericCarrying(CONSUMED, listOf(GEM), gold = Coins.of(45_000))
        val expected = listOf<DndEvent>(DndEvent.ItemUsed(ActorId.PLAYER, GEM)) to (Coins.of(45_000) to false)

        // When
        val played = fight.played(castingAt(CURE_WOUNDS.id, ALLY), 4, 4, rules = RULES)
        val actual = played.paid() to (played.state.gold to (GEM in played.state.actors.getValue(ActorId.PLAYER).inventory.items))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without the gem the party's gold pays for what the spell consumes`() {
        // Given
        val fight = theClericCarrying(CONSUMED, emptyList(), gold = Coins.of(45_000))
        val expected = listOf<DndEvent>(DndEvent.GoldSpent(Coins.of(30_000)))

        // When
        val actual = fight.played(castingAt(CURE_WOUNDS.id, ALLY), 4, 4, rules = RULES).paid()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge weighs a spell whose component is carried as one the party can pay for`() {
        // Given
        val bolt = GUIDING_BOLT.withMaterial(KEPT)
        val expected = threatOfTheClericKnowing(bolt, emptyList(), Coins.of(500)).let { it to true }

        // When
        val actual = threatOfTheClericKnowing(bolt, listOf(SYMBOL), Coins.None).let { it to (it > threatOfTheClericKnowing(bolt, emptyList(), Coins.None)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no item is the component of a spell that consumes only part of its components`() {
        // When
        val actual = runCatching { Spell.Material(Coins.of(30_000), Coins.of(10_000), setOf(GEM)) }.isFailure

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `a named item with no price is not the component`() {
        // Given
        val fight = theClericCarrying(KEPT.copy(items = setOf(UNPRICED)), listOf(UNPRICED))

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `the gem used up is the one carried, of those the spell names`() {
        // Given
        val fight = theClericCarrying(CONSUMED.copy(items = setOf(GEM, SECOND_GEM)), listOf(SECOND_GEM))
        val expected = listOf<DndEvent>(DndEvent.ItemUsed(ActorId.PLAYER, SECOND_GEM))

        // When
        val actual = fight.played(castingAt(CURE_WOUNDS.id, ALLY), 4, 4, rules = RULES).paid()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell with no costly components uses up nothing and pays nothing`() {
        // Given
        val cleric = aClericOnlyKnowing(CURE_WOUNDS, 1, 10).let { it.copy(inventory = Actor.Inventory(it.inventory.items + GEM, it.inventory.stowed)) }
        val arena = anArena(cleric to Square(5, 5), anAlly().copy(hp = 4) to Square(6, 5), aGoblin() to Square(5, 4))
        val fight = DndState(arena.actors.values.toList(), Coins.of(45_000), arena.difficulty, arena.combat)

        // When
        val actual = fight.played(castingAt(CURE_WOUNDS.id, ALLY), 4, 4, rules = RULES).paid()

        // Then
        assertEquals(emptyList(), actual)
    }
}
