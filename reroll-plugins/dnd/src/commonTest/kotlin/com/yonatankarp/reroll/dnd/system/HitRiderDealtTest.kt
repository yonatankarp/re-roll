package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A goliath's hit dealt with the features riding it (HitRiderFixture): each spends its use, deals its dice after the
// longsword's, and leaves what else it does on a goblin the hit did not drop.

private val PLAYER = ActorId.PLAYER

private fun Stepped.damage(): List<Pair<Int, DamageType>> = own.filterIsInstance<DndEvent.Damaged>().map { it.amount to checkNotNull(it.type) }

private fun Stepped.spent(): List<DndEvent> = own.filterIsInstance<DndEvent.ResourceSpent>()

private fun Stepped.left(): List<ActiveEffect> = own.filterIsInstance<DndEvent.EffectAdded>().map { it.effect }

private fun sourceOf(feature: com.yonatankarp.reroll.dnd.feature.Feature.Id) = ActiveEffect.Source.ofFeature(feature, 0)

class HitRiderDealtTest {
    @Test
    fun `fire's burn deals its d10 of fire after the longsword's 7`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected = listOf(7 to DamageType.Slashing, 6 to DamageType.Fire)

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN)), 3, 4, 6).damage()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire's burn spends a giant ancestry use`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected = listOf(anAncestryUseSpentBy())

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN)), 3, 4, 6).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit rolls fire's burn's d10 twice over`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected = listOf(5 to DamageType.Slashing, 11 to DamageType.Fire)

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN), critical = true), 1, 1, 1, 1, 5, 6).damage()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going on with the hit deals the longsword alone and spends nothing`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected = listOf(7 to DamageType.Slashing) to emptyList<DndEvent>()

        // When
        val dealt = fight.dealing(aLongswordHit(settled = true), 3, 4)
        val actual = dealt.damage() to dealt.spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two features riding the hit each spend and deal their dice in the order picked`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE, ACID))
        val expected = listOf(7 to DamageType.Slashing, 3 to DamageType.Acid, 6 to DamageType.Fire)

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(ACID_TOUCH, FIRES_BURN)), 3, 4, 3, 6).damage()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two features riding the hit each spend one use of their own pool in the order picked`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE, ACID))
        val expected = listOf(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("acids"), 1), anAncestryUseSpentBy())

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(ACID_TOUCH, FIRES_BURN)), 3, 4, 3, 6).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two features of one pool riding the hit spend a use of it each`() {
        // Given: Fire's Burn and Hill's Tumble both spend a giant-ancestry use
        val fight = theGoliathBeside(aGoliath(FIRE, HILL))
        val expected = listOf(anAncestryUseSpentBy(), anAncestryUseSpentBy())

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN, HILLS_TUMBLE)), 3, 4, 6).spent()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hill's tumble leaves a foe the hit did not hurt standing`() {
        // Given: immune to the longsword's Slashing damage
        val fight = theGoliathBeside(aGoliath(HILL), aSteelSkinnedFoe())
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(HILLS_TUMBLE)), 3, 4).left()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `frost's chill slows the goblin until the goliath's next turn starts`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FROST))
        val expected = listOf(
            ActiveEffect(sourceOf(FROSTS_CHILL), PLAYER, ActiveEffect.What.Changes(Modifier.Slowed), ActiveEffect.Lasts.UntilCastersNextTurn),
        )

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FROSTS_CHILL)), 3, 4, 2).left()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hill's tumble knocks the goblin prone`() {
        // Given
        val fight = theGoliathBeside(aGoliath(HILL))
        val expected = listOf(ActiveEffect(sourceOf(HILLS_TUMBLE), PLAYER, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded))

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(HILLS_TUMBLE)), 3, 4).left()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hill's tumble leaves a goblin already prone as it was`() {
        // Given
        val fight = theGoliathBeside(aGoliath(HILL), aGoblin(hp = 30, effects = listOf(given(Condition.Prone, by = GOBLIN))))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(HILLS_TUMBLE)), 3, 4).left()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hill's tumble leaves a foe immune to being prone standing`() {
        // Given
        val fight = theGoliathBeside(aGoliath(HILL), aFootlessFoe())
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(HILLS_TUMBLE)), 3, 4).left()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that drops the goblin still spends frost's chill's use and slows nothing`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FROST), aGoblin(hp = 8))
        val expected = listOf<DndEvent>(anAncestryUseSpentBy()) to emptyList<ActiveEffect>()

        // When
        val dealt = fight.dealing(aLongswordHit(riding = listOf(FROSTS_CHILL)), 3, 4, 2)
        val actual = dealt.spent() to dealt.left()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit the foe takes no damage from spends nothing on fire's burn and deals none of it`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE), aSteelSkinnedFoe())
        val expected = emptyList<Pair<Int, DamageType>>() to emptyList<DndEvent>()

        // When
        val dealt = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN)), 3, 4, 6)
        val actual = dealt.damage() to dealt.spent()

        // Then
        assertEquals(expected, actual)
    }
}
