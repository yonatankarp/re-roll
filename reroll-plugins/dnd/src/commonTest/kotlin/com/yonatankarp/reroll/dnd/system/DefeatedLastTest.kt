package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A hit's damage is one instance, however many parts it is dealt in: a goliath's longsword (HitRiderFixture, 7 Slashing
// on a 3 and a 4) drops a goblin of 5 Hit Points, and the rest of the hit is told before the goblin is told defeated.

private val PLAYER = ActorId.PLAYER

/** Hex the goliath cast on the goblin: 1d6 Necrotic on each of its hits. */
private val HEXED = ActiveEffect(
    HEXING, PLAYER, ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Necrotic)), ActiveEffect.Lasts.UntilEnded,
)

/** What the hit is told as: each part's damage and the goblin defeated, in the order they come. */
private fun Stepped.told(): List<Any> = events.mapNotNull { occurrence ->
    when (occurrence) {
        is Occurrence.Own -> (occurrence.event as? DndEvent.Damaged)?.let { it.amount to it.type }
        is Occurrence.Told -> occurrence.event as? NarrativeEvent.ActorDefeated
    }
}

class DefeatedLastTest {
    @Test
    fun `fire's burn on the killing blow is told before the goblin is defeated`() {
        // Given: Fire's Burn's d10 shows 6
        val fight = theGoliathBeside(aGoliath(FIRE), aGoblin(hp = 5))
        val expected = listOf(7 to DamageType.Slashing, 6 to DamageType.Fire, NarrativeEvent.ActorDefeated(GOBLIN))

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN)), 3, 4, 6).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hex's necrotic on the killing blow is told before the goblin is defeated`() {
        // Given: Hex's d6 shows 2
        val fight = theGoliathBeside(aGoliath(), aGoblin(hp = 5, effects = listOf(HEXED)))
        val expected = listOf(7 to DamageType.Slashing, 2 to DamageType.Necrotic, NarrativeEvent.ActorDefeated(GOBLIN))

        // When
        val actual = fight.dealing(aLongswordHit(), 3, 4, 2).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a killing blow of one part is told as before, the goblin defeated after it`() {
        // Given
        val fight = theGoliathBeside(aGoliath(), aGoblin(hp = 5))
        val expected = listOf(7 to DamageType.Slashing, NarrativeEvent.ActorDefeated(GOBLIN))

        // When
        val actual = fight.dealing(aLongswordHit(), 3, 4).told()

        // Then
        assertEquals(expected, actual)
    }
}
