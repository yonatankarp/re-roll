package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// What else a companion does with its turn: stands up first, picks up a weapon lying beside it, walks to a foe it
// can't reach, and with nothing worth doing finishes its turn as the rules finish any. The fighter companion on 5,5.

/** A goblin beside the companion, on 5,4. */
private fun aGoblinBeside() = aGoblin() to Square(5, 4)

/** A goblin far off on 5,25, 100 feet away. */
private fun aFarGoblin() = aGoblin() to Square(5, 25)

class PartyTurnTest {
    @Test
    fun `a prone companion stands up before attacking the goblin beside it`() {
        // Given
        val fight = theCompanionAmong(aCompanion(effects = listOf(given(Condition.Prone, by = GOBLIN))), aGoblinBeside())
        val expected = standUpOption().id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion picks up the dagger lying beside it before attacking`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblinBeside()).withLying(SrdItems.dagger, Square(5, 6))
        val expected = pickUpOption(0, "Dagger").id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having attacked, a companion picks up the dagger lying beside it`() {
        // Given
        val fight = theCompanionAmong(aCompanion(budget = ACTION_SPENT), aGoblinBeside())
            .withLying(SrdItems.dagger, Square(5, 6))
        val expected = pickUpOption(0, "Dagger").id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion walks toward a goblin only its shortbow reaches`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 15))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its movement spent and a goblin far off, a companion with nothing to hand dashes`() {
        // Given
        val fight = theCompanionAmong(aCompanion(carrying = emptyList()), aFarGoblin(), playerHp = 5).havingMoved(30)
        val expected = dashOption().id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its movement spent, a companion the goblin's shortbow could reach dodges, lowest on hit points with the player`() {
        // Given
        val fight = theCompanionAmong(aCompanion(carrying = emptyList()), aFarGoblin()).havingMoved(30)
        val expected = DODGE_OPTION.id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `charmed by the goblin beside it, a companion dodges when the player is lower`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(effects = listOf(given(Condition.Charmed, by = GOBLIN))),
            aGoblinBeside(),
            playerHp = 5,
        )
        val expected = DODGE_OPTION.id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `charmed by the goblin beside it and hurt, a companion takes its second wind`() {
        // Given
        val fight = theCompanionAmong(aCompanion(hp = 5, effects = listOf(given(Condition.Charmed, by = GOBLIN))), aGoblinBeside())
        val expected = secondWindOption(ALLY).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappled by the goblin beside it, a companion attacks it rather than escape`() {
        // Given
        val fight = theCompanionAmong(aCompanion(effects = listOf(grappledBy(GOBLIN))), aGoblinBeside())
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappled and charmed by the goblin beside it, a companion escapes when the player is lower`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(effects = listOf(grappledBy(GOBLIN), given(Condition.Charmed, by = GOBLIN))),
            aGoblinBeside(),
            playerHp = 5,
        )
        val expected = escapeOption(GOBLIN, 12, source = "tactic:grapple").id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with nothing worth attacking, a companion walks toward a ghost its longsword can't hurt`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(carrying = items("longsword")),
            aGoblin(statBlock = GHOST) to Square(5, 15),
            playerHp = 5,
        )
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
