package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Whom a companion attacks and with what: the attack the judge weighs worth most, the damage it likely deals as a
// share of the foe's Hit Points times what the foe deals a round, the first offered among equals. The fighter pregen
// offers its longsword, then its shortbow, then its Unarmed Strike, foe by foe in the order.

private val G0 = goblinNumbered(0)
private val G1 = goblinNumbered(1)
private val G2 = goblinNumbered(2)
private val CHIEF = ActorId("chief")

/** The companion with three goblins beside it on row 4, the one at [hurt] (0 to 2) on 3 Hit Points, the others on 10. */
private fun threeGoblinsBeside(hurt: Int?) = theCompanionAmong(
    aCompanion(),
    *listOf(G0, G1, G2).mapIndexed { place, id -> aGoblin(id, hp = if (place == hurt) 3 else 10) to Square(4 + place, 4) }
        .toTypedArray(),
)

class PartyAttackTest {
    @Test
    fun `beside a goblin the companion swings its longsword rather than shoot or punch`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 4))
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three goblins beside it the companion attacks the hurt one when it is first`() {
        // Given
        val expected = swinging("longsword", G0)

        // When
        val actual = threeGoblinsBeside(hurt = 0).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three goblins beside it the companion attacks the hurt one when it is in the middle`() {
        // Given
        val expected = swinging("longsword", G1)

        // When
        val actual = threeGoblinsBeside(hurt = 1).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three goblins beside it the companion attacks the hurt one when it is last`() {
        // Given
        val expected = swinging("longsword", G2)

        // When
        val actual = threeGoblinsBeside(hurt = 2).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three unhurt goblins beside it the companion attacks the first`() {
        // Given
        val expected = swinging("longsword", G0)

        // When
        val actual = threeGoblinsBeside(hurt = null).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion attacks a goblin before the chief beside it, whose blow takes less of its hit points`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(4, 4), aFreshChief(CHIEF) to Square(6, 4))
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only a shortbow the companion punches the goblin beside it rather than shoot with disadvantage`() {
        // Given
        val fight = theCompanionAmong(aCompanion(carrying = items("shortbow")), aGoblin() to Square(5, 4))
        val expected = strikingBareHanded(GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with two daggers throws one at a goblin 15 feet off`() {
        // Given
        val fight = theCompanionAmong(aCompanion(carrying = items("dagger", "dagger")), aGoblin() to Square(5, 8))
        val expected = throwing("dagger", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with two daggers throws one rather than shoot its shortbow`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(carrying = items("dagger", "dagger", "shortbow")),
            aGoblin() to Square(5, 8),
        )
        val expected = throwing("dagger", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion keeps its last dagger and walks up to the goblin 15 feet off`() {
        // Given
        val fight = theCompanionAmong(aCompanion(carrying = items("dagger")), aGoblin() to Square(5, 8))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bare unarmed strike is worth a quarter less to a fighter who has mastered the weapon it carries`() {
        // Given
        val fight = theCompanionAmong(aCompanion(carrying = items("shortbow")), aGoblin() to Square(5, 4))
        val strike = TurnChoice.Use(KnownAction.Id.UnarmedStrike, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
        val expected = 0.5002593750000001

        // When
        val actual = fight.worthOfTheTurns(strike)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bare unarmed strike is worth it all to a fighter with no weapon at hand`() {
        // Given
        val fight = theCompanionAmong(aCompanion(carrying = emptyList()), aGoblin() to Square(5, 4))
        val strike = TurnChoice.Use(KnownAction.Id.UnarmedStrike, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
        val expected = 0.6670125000000001

        // When
        val actual = fight.worthOfTheTurns(strike)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow that would drop the goblin is worth all it deals a round, no more`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin(hp = 3) to Square(5, 4))
        val swing = TurnChoice.Use(KnownAction.Id.Wielded(SrdItems.longsword), GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Bloodied))
        val expected = 1.7325000000000002

        // When
        val actual = fight.worthOfTheTurns(swing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no attack is still worth a quarter of an average foe's round to hurt`() {
        // Given
        val harmless = aGoblin(ActorId("h"), statBlock = HARMLESS)
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 4), harmless to Square(6, 4))
        val swing = TurnChoice.Use(KnownAction.Id.Wielded(SrdItems.longsword), harmless.id, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
        val expected = 0.09379863281250003

        // When
        val actual = fight.worthOfTheTurns(swing)

        // Then
        assertEquals(expected, actual)
    }
}
