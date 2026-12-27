package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.roguePregen
import com.yonatankarp.reroll.dnd.feature.STEADY_AIM
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A rogue companion: Cunning Action's Bonus Action Dash when walking alone won't bring a foe into reach, walking on
// after it, Steady Aim weighed (and never worth standing still for), and Sneak Attack's dice in what an attack is worth.
// The rogue pregen on 5,5 at the level the test names, in its gear unless the test says otherwise.

/** The rogue pregen at [level] as a companion, with [budget] of its turn left and [effects] on it, carrying [carrying]. */
private fun aRogue(
    level: Int,
    carrying: List<ContentId>? = null,
    budget: Actor.Budget = Actor.Budget.Whole,
    effects: List<ActiveEffect> = emptyList(),
) = aCompanion(
    pregen = SRD_ROGUE,
    build = roguePregen(level).built(),
    carrying = carrying,
    budget = budget,
    effects = effects,
)

private val BONUS_DASH = bonusDashOption().id

private val STEADY_AIMING = TurnChoice.UseFeature(ALLY, STEADY_AIM.id, 0, "Steady Aim")

private fun swingingAt(target: ActorId) =
    TurnChoice.Use(KnownAction.Id.Wielded(SrdItems.shortsword), target, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))

class PartyRogueTest {
    @Test
    fun `a rogue with a shortsword dashes with its bonus action toward a goblin 50 feet off`() {
        // Given
        val fight = theCompanionAmong(aRogue(2, carrying = items("shortsword")), aGoblin() to Square(5, 15))
        val expected = BONUS_DASH

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with a shortsword walks up to a goblin 35 feet off without dashing`() {
        // Given
        val fight = theCompanionAmong(aRogue(2, carrying = items("shortsword")), aGoblin() to Square(5, 12))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with its shortbow shoots a goblin 50 feet off rather than dash`() {
        // Given
        val fight = theCompanionAmong(aRogue(2), aGoblin() to Square(5, 15))
        val expected = swinging("shortbow", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having dashed with its bonus action, a rogue walks on toward the goblin`() {
        // Given
        val dashed = aRogue(
            2,
            carrying = items("shortsword"),
            budget = BONUS_ACTION_SPENT,
            effects = listOf(tookThe(Tactic.Dash, by = ALLY)),
        )
        val fight = theCompanionAmong(dashed, aGoblin() to Square(5, 15))
        val expected = squareAnswer(Square(4, 14))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having dashed, a rogue whose shortbow reaches a hurt goblin stays rather than walk to it`() {
        // Given
        val dashed = aRogue(2, budget = BONUS_ACTION_SPENT, effects = listOf(tookThe(Tactic.Dash, by = ALLY)))
        val fight = theCompanionAmong(
            dashed,
            aGoblin(hp = 3) to Square(15, 22),
            aGoblin(GOBLIN_2) to Square(15, 4),
            at = Square(15, 12),
            playerAt = Square(29, 29),
        )
        val expected = STAY_ANSWER

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having attacked, a rogue beside a goblin ends its turn`() {
        // Given
        val fight = theCompanionAmong(aRogue(2, budget = ACTION_SPENT), aGoblin() to Square(5, 4))
        val expected = PASS_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level three rogue attacks the goblin beside it rather than aim`() {
        // Given
        val fight = theCompanionAmong(aRogue(3), aGoblin() to Square(5, 4))
        val expected = swinging("shortsword", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `steady aim is worth a quarter of the rogue's round less three tenths for standing still`() {
        // Given
        val fight = theCompanionAmong(aRogue(3), aGoblin() to Square(5, 4))
        val expected = -0.20291031060112852

        // When
        val actual = fight.worthOfTheTurns(STEADY_AIMING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no action left to attack with, steady aim is only the cost of standing still`() {
        // Given
        val fight = theCompanionAmong(aRogue(3, budget = ACTION_SPENT), aGoblin() to Square(5, 8))
        val expected = -1.217461863606771

        // When
        val actual = fight.worthOfTheTurns(STEADY_AIMING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shortsword hit at a goblin the player stands beside is worth sneak attack's dice more`() {
        // Given
        val fight = theCompanionAmong(aRogue(1), aGoblin() to Square(5, 4), playerAt = Square(6, 3))
        val expected = 1.5552044921875

        // When
        val actual = fight.worthOfTheTurns(swingingAt(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue attacks the goblin the player stands beside, for its sneak attack`() {
        // Given
        val fight = theCompanionAmong(
            aRogue(1),
            aGoblin() to Square(4, 4),
            aGoblin(GOBLIN_2) to Square(6, 4),
            playerAt = Square(7, 3),
        )
        val expected = swinging("shortsword", GOBLIN_2)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having dashed, a rogue walks on toward the nearer goblin rather than a hurt one farther off`() {
        // Given
        val dashed = aRogue(
            2,
            carrying = items("shortsword"),
            budget = BONUS_ACTION_SPENT,
            effects = listOf(tookThe(Tactic.Dash, by = ALLY)),
        )
        val fight = theCompanionAmong(
            dashed,
            aGoblin(hp = 3) to Square(15, 22),
            aGoblin(GOBLIN_2) to Square(15, 4),
            at = Square(15, 12),
            playerAt = Square(29, 29),
        )
        val expected = squareAnswer(Square(14, 5))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `among five goblins the fight is likely to last four rounds at most, and steady aim weighs one of them`() {
        // Given
        val goblins = listOf(Square(4, 4), Square(5, 4), Square(6, 4), Square(4, 6), Square(6, 6))
            .mapIndexed { place, square -> aGoblin(goblinNumbered(place + 1)) to square }
        val fight = theCompanionAmong(aRogue(3), *goblins.toTypedArray())
        val expected = -0.05394010416666667

        // When
        val actual = fight.worthOfTheTurns(STEADY_AIMING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside a goblin on 2 hit points the fight is likely to last at least a round, all of which steady aim weighs`() {
        // Given
        val fight = theCompanionAmong(aRogue(3), aGoblin(hp = 2) to Square(5, 4))
        val expected = -0.21576041666666668

        // When
        val actual = fight.worthOfTheTurns(STEADY_AIMING)

        // Then
        assertEquals(expected, actual)
    }
}
