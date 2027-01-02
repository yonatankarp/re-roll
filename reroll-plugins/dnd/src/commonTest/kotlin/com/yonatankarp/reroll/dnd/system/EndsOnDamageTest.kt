package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What any damage ends, logged right after the damage: each effect that ends on damage runs out once, before whatever
// the damage tells; what does not end on damage stays. The player and a goblin, the goblin asleep.

private val PLAYER = ActorId.PLAYER

private fun aGoblinBearing(vararg effects: ActiveEffect, hp: Int = 10, tempHp: Int = 0): DndState =
    aFight(fighter(PLAYER), fighter(GOBLIN, Actor.Side.Enemy, hp = hp, effects = effects.toList()).copy(tempHp = tempHp))

private fun DndState.piercedFor(amount: Int) = dealt(GOBLIN, null, mapOf(DamageType.Piercing to amount), false, SRD_RULEBOOK, noDice())

private fun wokenFrom(effect: ActiveEffect): Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectRanOut(GOBLIN, effect))

class EndsOnDamageTest {
    @Test
    fun `a point of damage wakes a sleeping goblin, logged right after the damage`() {
        // Given
        val fight = aGoblinBearing(putToSleep())
        val expected = listOf(damagedBy(GOBLIN, 1, DamageType.Piercing), wokenFrom(putToSleep()))

        // When
        val actual = fight.piercedFor(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleep held twice runs out once, and the grovelling beside it stays`() {
        // Given
        val fight = aGoblinBearing(putToSleep(), GROVELLING, putToSleep())
        val expected = listOf(damagedBy(GOBLIN, 1, DamageType.Piercing), wokenFrom(putToSleep()))

        // When
        val actual = fight.piercedFor(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage its temporary hit points take still wakes the goblin`() {
        // Given
        val fight = aGoblinBearing(putToSleep(), tempHp = 5)
        val expected = listOf(damagedBy(GOBLIN, 2, DamageType.Piercing), wokenFrom(putToSleep()))

        // When
        val actual = fight.piercedFor(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleeping goblin dropped wakes before it is told defeated`() {
        // Given
        val fight = aGoblinBearing(putToSleep(), hp = 3)
        val expected = listOf(
            damagedBy(GOBLIN, 4, DamageType.Piercing), wokenFrom(putToSleep()), Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)),
        )

        // When
        val actual = fight.piercedFor(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage wakes no one`() {
        // Given
        val fight = aGoblinBearing(putToSleep())
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.piercedFor(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleep only a shake ends stays through the damage`() {
        // Given
        val shakenOnly = putToSleep().copy(endsOnDamage = false)
        val fight = aGoblinBearing(shakenOnly)
        val expected = listOf(damagedBy(GOBLIN, 1, DamageType.Piercing))

        // When
        val actual = fight.piercedFor(1)

        // Then
        assertEquals(expected, actual)
    }
}
