package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.A_LONG_PRAYER
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A cleric companion healing: bringing one down back up is worth the greater of its round and half an average foe's,
// twice that for the player; the action and the Bonus Action are planned together, as only one of them may spend the
// turn's slot, and a slot is spent only on a fresh turn. A healer keeps its last slot to bring someone back. The cleric
// pregen on 5,5 at level 1 (two level 1 slots), in its gear; a goblin warrior on 5,4; the player far off on 20,20
// unless the test moves it.

private val PLAYER = ActorId.PLAYER
private val THE_GOBLIN = aGoblin() to Square(5, 4)

/**
 * The cleric pregen at [level] as a companion, at [hp], with [budget] of its turn left, having spent [spent] and Channel
 * Divinity.
 */
private fun aCleric(
    level: Int = 1,
    hp: Int? = null,
    budget: Actor.Budget = Actor.Budget.Whole,
    spent: Actor.Spent = Actor.Spent.Nothing,
) = aCompanion(
    pregen = SRD_CLERIC, build = clericPregen(level).built(), hp = hp, budget = budget,
    spent = withChannelDivinitySpent(level, spent),
)

/** The cleric pregen at level 1 as a companion knowing only the [levelled] spells and Sacred Flame, having spent [spent]. */
private fun aClericKnowing(vararg levelled: Spell, spent: Actor.Spent) =
    aCompanion(pregen = SRD_CLERIC, build = clericPregen(1, levelled = levelled.toList()).built(), spent = spent)

private fun casting(key: String, target: ActorId) = Option.Id("$key|${target.value}")

/** The player on 8,8, 15 feet from the cleric, at [hp]. */
private fun theClericWithThePlayerAt(hp: Int, cleric: Actor = aCleric()) =
    theCompanionAmong(cleric, THE_GOBLIN, playerAt = Square(8, 8), playerHp = hp)

class PartyHealTest {
    @Test
    fun `with a fighter down beside it a cleric heals it with healing word and keeps its action`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aCompanion(ActorId("f"), hp = 0) to Square(6, 5), THE_GOBLIN)
        val expected = casting(HEALING_WORD_KEY, ActorId("f"))

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bringing a downed fighter back up with cure wounds is worth its round, less the slot`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aCompanion(ActorId("f"), hp = 0) to Square(6, 5), THE_GOBLIN)
        val cure = TurnChoice.Cast(CURE_WOUNDS.id, TurnChoice.Cast.Aim.At(ActorId("f"), TurnChoice.Use.Looks.HitPoints(0)))
        val expected = 4.8455859375

        // When
        val actual = fight.worthOfTheTurns(cure)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bringing the player back up is worth twice as much`() {
        // Given
        val fight = theClericWithThePlayerAt(hp = 0)
        val word = TurnChoice.Cast(HEALING_WORD.id, TurnChoice.Cast.Aim.At(PLAYER, TurnChoice.Use.Looks.HitPoints(0)))
        val expected = 10.032637500000002

        // When
        val actual = fight.worthOfTheTurns(word)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player down a cleric heals it with healing word`() {
        // Given
        val fight = theClericWithThePlayerAt(hp = 0)
        val expected = casting(HEALING_WORD_KEY, PLAYER)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player on 2 hit points a cleric heals it with healing word`() {
        // Given
        val fight = theClericWithThePlayerAt(hp = 2)
        val expected = casting(HEALING_WORD_KEY, PLAYER)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent a cleric spends no slot, even on the player down, and ends its turn`() {
        // Given
        val fight = theClericWithThePlayerAt(hp = 0, aCleric(budget = ACTION_SPENT))
        val expected = PASS_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one slot left and no one hurt a cleric keeps it and calls down sacred flame`() {
        // Given
        val fight = theCompanionAmong(aCleric(spent = slotsSpent(1 to 1)), THE_GOBLIN)
        val expected = casting(SACRED_FLAME_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one slot left a cleric spends it to bring the player back up`() {
        // Given
        val fight = theClericWithThePlayerAt(hp = 0, aCleric(spent = slotsSpent(1 to 1)))
        val expected = casting(HEALING_WORD_KEY, PLAYER)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 cleric brings the player back up with healing word and its lowest slot`() {
        // Given
        val fight = theClericWithThePlayerAt(hp = 0, aCleric(level = 3, hp = 20))
        val expected = casting(HEALING_WORD_KEY, PLAYER)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing word on the player at 2 hit points is worth what it keeps it standing through, less the slot`() {
        // Given
        val fight = theClericWithThePlayerAt(hp = 2)
        val word = TurnChoice.Cast(HEALING_WORD.id, TurnChoice.Cast.Aim.At(PLAYER, TurnChoice.Use.Looks.HitPoints(2)))
        val expected = 6.064641677706283

        // When
        val actual = fight.worthOfTheTurns(word)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 cleric with one level 2 slot left keeps it and calls down sacred flame`() {
        // Given
        val fight = theCompanionAmong(aCleric(level = 3, hp = 20, spent = slotsSpent(1 to 4, 2 to 1)), THE_GOBLIN)
        val expected = casting(SACRED_FLAME_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 cleric with two level 2 slots left casts guiding bolt`() {
        // Given
        val fight = theCompanionAmong(aCleric(level = 3, hp = 20, spent = slotsSpent(1 to 4)), THE_GOBLIN)
        val expected = casting(GUIDING_BOLT_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric knowing cure wounds before guiding bolt keeps its last slot`() {
        // Given
        val fight = theCompanionAmong(aClericKnowing(CURE_WOUNDS, GUIDING_BOLT, spent = slotsSpent(1 to 1)), THE_GOBLIN)
        val expected = casting(SACRED_FLAME_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric knowing healing word after guiding bolt keeps its last slot`() {
        // Given
        val fight = theCompanionAmong(aClericKnowing(GUIDING_BOLT, HEALING_WORD, spent = slotsSpent(1 to 1)), THE_GOBLIN)
        val expected = casting(SACRED_FLAME_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric knowing no healing spends its last slot on guiding bolt`() {
        // Given
        val fight = theCompanionAmong(aClericKnowing(GUIDING_BOLT, spent = slotsSpent(1 to 1)), THE_GOBLIN)
        val expected = casting(GUIDING_BOLT_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric whose only heal is cast only between fights spends its last slot on guiding bolt`() {
        // Given
        val fight = theCompanionAmong(aClericKnowing(GUIDING_BOLT, A_LONG_PRAYER, spent = slotsSpent(1 to 1)), THE_GOBLIN)
        val expected = casting(GUIDING_BOLT_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
