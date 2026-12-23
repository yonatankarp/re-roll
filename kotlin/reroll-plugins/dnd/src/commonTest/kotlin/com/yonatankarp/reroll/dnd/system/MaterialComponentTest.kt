package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.CHROMATIC_ORB
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.DISSONANT_WHISPERS
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell with costly Material components, cast by a member of the party: offered only while the party's gold covers
// what they are worth, and the part the spell consumes paid each time it is cast. Cure Wounds and Chromatic Orb stand in,
// given components of 300 GP (consumed, as Revivify's diamond) or 50 GP (kept, as the orb's own diamond). The caster
// stands on 5,5, its ally on 6,5, a goblin warrior on 5,4.

private const val CHROMATIC_ORB_KEY = "spell:srd52:spell/chromatic-orb"

private val CONSUMED = Spell.Material(Coins.of(30_000), Coins.of(30_000))
private val KEPT = Spell.Material(Coins.of(5_000))

private fun Spell.withMaterial(material: Spell.Material) = Spell(id, level, range, resolves, castingTime, concentration, creatureTypes, seen, material)

private val CURING_DIAMOND = CURE_WOUNDS.withMaterial(CONSUMED)
private val CURING_KEPT = CURE_WOUNDS.withMaterial(KEPT)
private val ORB_KEPT = CHROMATIC_ORB.withMaterial(KEPT)
private val WHISPERS_KEPT = DISSONANT_WHISPERS.withMaterial(KEPT)

/** The cleric knowing [spell] beside its ally of 4 Hit Points and a goblin, the party holding [gold]. */
private fun theClericKnowing(spell: Spell, gold: Coins): DndState {
    val fight = anArena(aClericOnlyKnowing(spell, 1, 10) to Square(5, 5), anAlly().copy(hp = 4) to Square(6, 5), aGoblin() to Square(5, 4))
    return DndState(fight.actors.values.toList(), gold, fight.difficulty, fight.combat)
}

/** The wizard knowing [spell] as its only levelled spell, or none, before a goblin, the party holding [gold]. */
private fun theWizardKnowing(spell: Spell?, gold: Coins): DndState {
    val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOfNotNull(spell)).built())
    val fight = anArena(wizard to Square(5, 5), aGoblin() to Square(5, 1))
    return DndState(fight.actors.values.toList(), gold, fight.difficulty, fight.combat)
}

private fun Played.goldSpent(): List<Occurrence<DndEvent>> = events.filter { (it as? Occurrence.Own)?.event is DndEvent.GoldSpent }

class MaterialComponentTest {
    @Test
    fun `the cleric whose party holds the components' worth is offered the spell`() {
        // Given
        val fight = theClericKnowing(CURING_DIAMOND, Coins.of(30_000))
        val expected = listOf(castingOption(CURE_WOUNDS_KEY, ActorId.PLAYER), castingOption(CURE_WOUNDS_KEY, ALLY, looks = "4 HP"))

        // When
        val actual = fight.castingOffered(CURE_WOUNDS_KEY).map { it.id }

        // Then
        assertEquals(expected.map { it.id }, actual)
    }

    @Test
    fun `a copper short of the components' worth it is not offered`() {
        // Given
        val fight = theClericKnowing(CURING_DIAMOND, Coins.of(29_999))

        // When
        val actual = fight.castingOffered(CURE_WOUNDS_KEY)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a spell whose components are kept is not offered without their worth either`() {
        // Given
        val fight = theClericKnowing(CURING_KEPT, Coins.of(4_999))

        // When
        val actual = fight.castingOffered(CURE_WOUNDS_KEY)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `casting it pays what it consumes once`() {
        // Given
        val fight = theClericKnowing(CURING_DIAMOND, Coins.of(45_000))
        val expected = listOf<Occurrence<DndEvent>>(Occurrence.Own(DndEvent.GoldSpent(Coins.of(30_000)))) to Coins.of(15_000)

        // When
        val played = fight.played(castingAt(CURE_WOUNDS.id, ALLY), 4, 4)
        val actual = played.goldSpent() to played.state.gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `components the spell does not consume cost nothing to cast`() {
        // Given
        val fight = theClericKnowing(CURING_KEPT, Coins.of(5_000))
        val expected = emptyList<Occurrence<DndEvent>>() to Coins.of(5_000)

        // When
        val played = fight.played(castingAt(CURE_WOUNDS.id, ALLY), 4, 4)
        val actual = played.goldSpent() to played.state.gold

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack with costly components is not offered without their worth`() {
        // Given
        val fight = theWizardKnowing(ORB_KEPT, Coins.of(4_999))

        // When
        val actual = fight.castingOffered(CHROMATIC_ORB_KEY)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `with their worth the spell attack is offered at the goblin`() {
        // Given
        val fight = theWizardKnowing(ORB_KEPT, Coins.of(5_000))
        val expected = listOf(castingOption(CHROMATIC_ORB_KEY, GOBLIN).id)

        // When
        val actual = fight.castingOffered(CHROMATIC_ORB_KEY).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge weighs a wizard who cannot pay for its orb as one who never learned it`() {
        // Given
        val poor = theWizardKnowing(ORB_KEPT, Coins.of(4_999))
        val expected = theWizardKnowing(null, Coins.None).threatOf()

        // When
        val actual = poor.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge weighs the orb once the party can pay for it`() {
        // Given
        val rich = theWizardKnowing(ORB_KEPT, Coins.of(5_000))
        val expected = theWizardKnowing(CHROMATIC_ORB, Coins.of(5_000)).threatOf()

        // When
        val actual = rich.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge weighs a saving throw spell it cannot pay for as nothing`() {
        // Given
        val expected = theWizardKnowing(null, Coins.None).threatOf() to theWizardKnowing(DISSONANT_WHISPERS, Coins.None).threatOf()

        // When
        val actual = theWizardKnowing(WHISPERS_KEPT, Coins.of(4_999)).threatOf() to theWizardKnowing(WHISPERS_KEPT, Coins.of(5_000)).threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon needs no components however poor the party`() {
        // Given
        val fight = theClericKnowing(CURING_DIAMOND, Coins.None)
        val cleric = fight.actors.getValue(ActorId.PLAYER)
        val weapons = cleric.knownActions(JUDGE_RULEBOOK).filterNot { it.id.isSpell }

        // When
        val actual = weapons.isNotEmpty() && weapons.all { fight.hasMaterialFor(cleric, it, JUDGE_RULEBOOK) }

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `a monster needs no components and pays for none`() {
        // Given
        val fight = theClericKnowing(CURING_DIAMOND, Coins.None)
        val goblin = fight.actors.getValue(GOBLIN)

        // When
        val actual = fight.hasMaterialFor(goblin, CURING_DIAMOND, JUDGE_RULEBOOK) to goblin.materialSpent(CURING_DIAMOND, JUDGE_RULEBOOK)

        // Then
        assertEquals(true to emptyList(), actual)
    }
}
