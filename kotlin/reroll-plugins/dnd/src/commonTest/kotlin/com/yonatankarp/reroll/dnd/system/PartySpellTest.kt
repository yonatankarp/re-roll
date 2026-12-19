package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A cleric companion and its spells: a spell slot is spent only on a fresh turn, before the Bonus Action, and is priced
// by its level, dear while the fight is easily won and cheap while the party is pressed. Guiding Bolt is worth its
// damage and the Advantage its hit gives the next attack. The cleric pregen on 5,5 at the level the test names, in its
// gear.

/**
 * The cleric pregen at [level] as a companion, having spent Channel Divinity, at [hp], with [budget] of its turn left,
 * carrying [carrying].
 */
private fun aCleric(
    level: Int = 1,
    hp: Int? = null,
    budget: Actor.Budget = Actor.Budget.Whole,
    carrying: Boolean = false,
) = aCompanion(
    pregen = SRD_CLERIC,
    build = clericPregen(level).built(),
    hp = hp,
    budget = budget,
    spent = withChannelDivinitySpent(level, Actor.Spent.Nothing),
    carrying = if (carrying) thePlayer(SRD_CLERIC).inventory.items + SrdItems.potionOfHealing else null,
)

/** The answer that casts the spell of [key] at [target], with a higher [slot] when one is named. */
private fun casting(key: String, target: ActorId, slot: Int? = null) =
    Option.Id("$key|${target.value}" + slot?.let { "|$it" }.orEmpty())

/** Guiding Bolt cast at the goblin, with [slot] or the lowest that will do. */
private fun aBolt(slot: Spell.Level? = null) =
    TurnChoice.Use(KnownAction.Id.Cast(GUIDING_BOLT.id), GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt), slot)

/** Guiding Bolt's opening on a goblin, cast by [caster]. */
private fun boltOpeningBy(caster: ActorId) = ActiveEffect(
    ActiveEffect.Source.of(GUIDING_BOLT_KEY), caster, ActiveEffect.What.Changes(Modifier.OpenToTheNextAttack),
    ActiveEffect.Lasts.UntilCastersNextTurnEnds,
)

/** The cleric's Help on a goblin's check, an effect of the cleric's that is no bolt's. */
private val A_HELP = ActiveEffect(
    ActiveEffect.Source.of("tactic:help"), ALLY, ActiveEffect.What.Changes(Modifier.AdvantageOnChecks),
    ActiveEffect.Lasts.UntilCastersNextTurn,
)

class PartySpellTest {
    @Test
    fun `on a fresh turn beside a goblin a cleric blesses, worth a little more than guiding bolt`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin() to Square(5, 4))
        val expected = Option.Id("$BLESS_KEY|pick")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent a cleric keeps its slot and calls down sacred flame`() {
        // Given
        val fight = theCompanionAmong(aCleric(budget = BONUS_ACTION_SPENT), aGoblin() to Square(5, 4))
        val expected = casting(SACRED_FLAME_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt cleric casts cure wounds on itself before drinking the potion worth more, so the slot goes first`() {
        // Given
        val fight = theCompanionAmong(aCleric(hp = 4, carrying = true), aGoblin() to Square(5, 4))
        val expected = casting(CURE_WOUNDS_KEY, ALLY)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin on 3 hit points sacred flame does better than guiding bolt, and the slot is kept`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin(hp = 3) to Square(5, 4))
        val expected = casting(SACRED_FLAME_KEY, GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `guiding bolt is worth what it likely deals and its advantage less its slot's price`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin() to Square(5, 4))
        val expected = 0.8056237071093753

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
        val expected = 0.9751145301562503

        // When
        val actual = fight.worthOfTheTurns(aBolt())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight that presses the party a second level slot's die is worth more than its price`() {
        // Given
        val expected = 1.2033346668750002

        // When
        val actual = aPressedLevelThreeCleric().worthOfTheTurns(aBolt(Spell.Level.of(2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pressed level three cleric heals itself with cure wounds and a second level slot`() {
        // Given
        val expected = casting(CURE_WOUNDS_KEY, ALLY, slot = 2)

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

    @Test
    fun `at a goblin its own guiding bolt left open, the bolt is worth no more advantage`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin(effects = listOf(boltOpeningBy(ALLY))) to Square(5, 4))
        val expected = 1.3131808593750005

        // When
        val actual = fight.worthOfTheTurns(aBolt())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin another's guiding bolt left open, the bolt is still worth its own advantage`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin(effects = listOf(boltOpeningBy(ActorId.PLAYER))) to Square(5, 4))
        val expected = 1.4918449218750005

        // When
        val actual = fight.worthOfTheTurns(aBolt())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin holding only something else of the cleric's, the bolt is worth its advantage`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin(effects = listOf(A_HELP)) to Square(5, 4))
        val expected = 0.8056237071093753

        // When
        val actual = fight.worthOfTheTurns(aBolt())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin its own bolt left open behind another of its effects, the bolt is worth no more advantage`() {
        // Given
        val fight = theCompanionAmong(aCleric(), aGoblin(effects = listOf(A_HELP, boltOpeningBy(ALLY))) to Square(5, 4))
        val expected = 1.3131808593750005

        // When
        val actual = fight.worthOfTheTurns(aBolt())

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
