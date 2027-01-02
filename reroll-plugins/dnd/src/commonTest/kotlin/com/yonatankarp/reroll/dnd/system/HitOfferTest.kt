package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Answering the goliath's offer of features on its longsword hit on the goblin (HitRiderFixture).

private val AN_OFFER = HitOffer(ActorId.PLAYER, aLongswordHit(riding = listOf(ACID_TOUCH)), listOf(FIRES_BURN, HILLS_TUMBLE))

class HitOfferTest {
    @Test
    fun `using the tumble puts it on the hit after what already rides it`() {
        // Given
        val expected: DndFrame = aLongswordHit(riding = listOf(ACID_TOUCH, HILLS_TUMBLE))

        // When
        val actual = AN_OFFER.answered(Option.Id("feature:$HILLS_TUMBLE"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going on with the hit settles it with what already rides it`() {
        // Given
        val expected: DndFrame = aLongswordHit(riding = listOf(ACID_TOUCH), settled = true)

        // When
        val actual = AN_OFFER.answered(Option.Id("decline"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer not offered is refused`() {
        // Given
        val expected = "Not a feature offered on the hit: feature:$FROSTS_CHILL"

        // When
        val actual = assertFailsWith<Refusal> { AN_OFFER.answered(Option.Id("feature:$FROSTS_CHILL")) }.message

        // Then
        assertEquals(expected, actual)
    }
}
