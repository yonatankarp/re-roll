package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A cleric companion casting Guiding Bolt: a spell slot is spent only on a fresh turn, before the Bonus Action, and is
// priced by its level, dear while the fight is easily won and cheap while the party is pressed. The cleric pregen on
// 5,5 at the level the test names, in its gear, knowing Guiding Bolt as its only levelled spell. (The hit's Advantage for the next attack is not played yet, so the
// worth here is the bolt's damage alone.)

/** The cleric pregen at [level] as a companion, at [hp], with [budget] of its turn left, carrying [carrying]. */
private fun aCleric(
    level: Int = 1,
    hp: Int? = null,
    budget: Actor.Budget = Actor.Budget.Whole,
    carrying: Boolean = false,
) = aCompanion(
    pregen = SRD_CLERIC,
    build = clericPregen(level, levelled = listOf(GUIDING_BOLT)).built(),
    hp = hp,
    budget = budget,
    carrying = if (carrying) thePlayer(SRD_CLERIC).inventory.items + SrdItems.potionOfHealing else null,
)

/** The answer that casts Guiding Bolt at [target] with the lowest slot that will do. */
private fun boltAt(target: ActorId) = Option.Id("spell:srd52:spell/guiding-bolt|${target.value}")

/** Guiding Bolt cast at the goblin, with [slot] or the lowest that will do. */
private fun aBolt(slot: Spell.Level? = null) =
    TurnChoice.Use(KnownAction.Id.Cast(GUIDING_BOLT.id), GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt), slot)

class PartySpellTest {
    @Test
    fun `on a fresh turn a cleric casts guiding bolt at the goblin beside it`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin() to Square(5, 4))
        val expected = boltAt(GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent a cleric keeps its slot and swings its mace`() {
        // Given
        val fight = theCompanionAmong(aCleric(budget = BONUS_ACTION_SPENT), aGoblin() to Square(5, 4))
        val expected = swinging("mace", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt cleric casts guiding bolt before drinking the potion worth more, so the slot goes first`() {
        // Given
        val fight = theCompanionAmong(aCleric(hp = 4, carrying = true), aGoblin() to Square(5, 4))
        val expected = boltAt(GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin on 3 hit points a cleric's mace does as well, and the slot is kept`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin(hp = 3) to Square(5, 4))
        val expected = swinging("mace", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `guiding bolt is worth what it likely deals less its slot's price`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin() to Square(5, 4))
        val expected = 0.7222494726562503

        // When
        val actual = fight.worthOfTheTurns(aBolt())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight that presses the party a slot costs less`() {
        // Given
        val fight = theCompanionAmong(
            aCleric(hp = 3),
            aGoblin() to Square(5, 4),
            aGoblin(GOBLIN_2) to Square(4, 4),
            aFreshChief(ActorId("chief")) to Square(6, 4),
            playerHp = 3,
        )
        val expected = 0.9506178773437503

        // When
        val actual = fight.worthOfTheTurns(aBolt())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight that presses the party a second level slot's die is worth more than its price`() {
        // Given
        val expected = 1.1789862820312502

        // When
        val actual = aPressedLevelThreeCleric().worthOfTheTurns(aBolt(Spell.Level.of(2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pressed level three cleric casts guiding bolt with a second level slot`() {
        // Given
        val expected = Option.Id("spell:srd52:spell/guiding-bolt|goblin|2")

        // When
        val actual = aPressedLevelThreeCleric().partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent a wizard still casts fire bolt, a cantrip that spends no slot`() {
        // Given
        val wizard = aCompanion(pregen = SRD_WIZARD, budget = BONUS_ACTION_SPENT)
        val fight = theCompanionAmong(wizard, aGoblin() to Square(5, 11))
        val expected = Option.Id("spell:srd52:spell/fire-bolt|goblin")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}

/** A level three cleric on 3 Hit Points beside two goblins and the chief, the player on 3 Hit Points far off. */
private fun aPressedLevelThreeCleric() = theCompanionAmong(
    aCleric(level = 3, hp = 3),
    aGoblin() to Square(5, 4),
    aGoblin(GOBLIN_2) to Square(4, 4),
    aFreshChief(ActorId("chief")) to Square(6, 4),
    playerHp = 3,
)
