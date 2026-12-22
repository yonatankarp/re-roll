package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A barbarian can't enter its Rage while wearing Heavy armour, and a Rage ends early, as the fight is looked at, once its
// barbarian wears Heavy armour. Medium armour, as its scale mail, and Heavy armour stowed in its pack change nothing.
// Other changes that last, as Innate Sorcery's, are not held back by it. The barbarian beside a goblin, in the third
// round.

private val PLAYER = ActorId.PLAYER

private fun wearing(barbarian: Actor, vararg items: String, stowed: List<String> = emptyList()) =
    barbarian.copy(inventory = Actor.Inventory((items.toList() + stowed).map(::srdItem), stowed.map(::srdItem)))

private fun looked(barbarian: Actor): List<Occurrence<DndEvent>> =
    aGoblinBesideTheBarbarian(barbarian).inRound(3).running(DndFrame.CheckCombatEnd).events

class RageHeavyArmorTest {
    @Test
    fun `a barbarian in chain mail may not rage`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(aGoblinBesideTheBarbarian(wearing(aBarbarian(), "longsword", "chain-mail")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian in scale mail may rage`() {
        // Given
        val expected = listOf(RAGE_OPTION.id.value)

        // When
        val actual = featuresOffered(aGoblinBesideTheBarbarian(wearing(aBarbarian(), "longsword", "scale-mail")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with chain mail in its pack may rage`() {
        // Given
        val expected = listOf(RAGE_OPTION.id.value)

        // When
        val actual = featuresOffered(aGoblinBesideTheBarbarian(wearing(aBarbarian(), "longsword", stowed = listOf("chain-mail"))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer in chain mail may still unleash innate sorcery`() {
        // Given
        val expected = listOf(INNATE_SORCERY_OPTION.id.value)

        // When
        val actual = featuresOffered(aGoblinBesideTheSorcerer(wearing(aSorcerer(), "dagger", "chain-mail")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian in chain mail loses its rage`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectEnded(PLAYER, RAGE_SOURCE, PLAYER)))

        // When
        val actual = looked(wearing(aBarbarian(*raged(103).toTypedArray()), "longsword", "chain-mail"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian in scale mail keeps its rage`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = looked(wearing(aBarbarian(*raged(103).toTypedArray()), "longsword", "scale-mail"))

        // Then
        assertEquals(expected, actual)
    }
}
