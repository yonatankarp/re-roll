package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Before a goliath's hit is dealt, the features it may use on it are offered (HitRiderFixture): the player is asked,
// a companion takes the first at once, and none is offered once it has no use for it.

private val PLAYER = ActorId.PLAYER

private fun Stepped.asked(): Question? = next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.question()

private fun Stepped.offered(): List<Any>? =
    (next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.resume as? HitOffer)?.features

class HitRiderOfferTest {
    @Test
    fun `the goliath is asked about fire's burn before any damage is rolled, told nothing of the goblin's armour`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected = Question(
            "dnd5.5e:hit:player:ride", PLAYER, "Your attack hits. Use a feature on the hit?",
            listOf(Option(Option.Id("feature:$FIRES_BURN"), "Use $FIRES_BURN"), Option(Option.Id("decline"), "Go on with the hit")),
        )

        // When
        val actual = fight.dealing(aLongswordHit()).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath with no feature used on a hit is dealt its hit at once`() {
        // Given
        val fight = theGoliathBeside(aGoliath())
        val expected: Question? = null

        // When
        val actual = fight.dealing(aLongswordHit(), 3, 4).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no giant ancestry use left nothing is offered`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE, spent = 2))
        val expected: Question? = null

        // When
        val actual = fight.dealing(aLongswordHit(), 3, 4).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after fire's burn the tumble is offered again while a second use is left`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE, HILL))
        val expected = listOf(HILLS_TUMBLE)

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN))).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire's burn riding on the last use leaves none for the tumble, which shares its pool`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE, HILL, spent = 1))
        val expected: Question? = null

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN)), 3, 4, 5).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature of another pool is still offered after fire's burn takes the last giant ancestry use`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE, ACID, spent = 1))
        val expected = listOf(ACID_TOUCH)

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN))).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature already riding the hit is not offered again though a use is left`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected: Question? = null

        // When
        val actual = fight.dealing(aLongswordHit(riding = listOf(FIRES_BURN)), 3, 4, 5).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going on with the hit asks nothing more`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected: Question? = null

        // When
        val actual = fight.dealing(aLongswordHit(settled = true), 3, 4).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tumble is offered against a large foe`() {
        // Given
        val fight = theGoliathBeside(aGoliath(HILL), aFoeOfSize(Size.Large))
        val expected = listOf(HILLS_TUMBLE)

        // When
        val actual = fight.dealing(aLongswordHit()).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tumble is not offered against a huge foe`() {
        // Given
        val fight = theGoliathBeside(aGoliath(HILL), aFoeOfSize(Size.Huge))
        val expected: Question? = null

        // When
        val actual = fight.dealing(aLongswordHit(), 3, 4).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire's burn reaches a foe 120 feet off`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE), at = Square(5, 29))
        val expected = listOf(FIRES_BURN)

        // When
        val actual = fight.dealing(aLongswordHit()).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire's burn does not reach a foe 125 feet off`() {
        // Given
        val fight = anArena(aGoliath(FIRE) to Square(5, 0), aGoblin(hp = 30) to Square(5, 25))
        val expected: Question? = null

        // When
        val actual = fight.dealing(aLongswordHit(), 3, 4).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath companion uses fire's burn at once`() {
        // Given
        val fight = theGoliathBeside(aGoliathCompanion(FIRE))
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(aLongswordHit(riding = listOf(FIRES_BURN), attacker = ALLY)))

        // When
        val actual = fight.dealing(aLongswordHit(attacker = ALLY)).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tactics use the first feature offered on the hit`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE, HILL))
        val asked = fight.dealing(aLongswordHit()).next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision
        val expected = Option.Id("feature:$FIRES_BURN")

        // When
        val actual = RIDER_RULES.tactical(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }
}
