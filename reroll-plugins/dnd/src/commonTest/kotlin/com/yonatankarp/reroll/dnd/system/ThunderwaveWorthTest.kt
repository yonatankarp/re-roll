package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion on 5,5 weighing Thunderwave, aimed where the rules aim it: each foe caught worth the share of its
// Hit Points it likely loses (all of 2d8 on a failed Constitution save, half on a success) times what it deals a round,
// each friend caught costing half again as much of the greater of its round and an average foe's, less the slot's price.
// Its own round counts Thunderwave's for two foes while two are left. The cleric player far off on 20,20, and the friends
// clerics too.

private val AIMED = TurnChoice.Cast(THUNDERWAVE.id, TurnChoice.Cast.Aim.Area)

/** The wizard companion of [level] knowing Thunderwave, having spent [spent], at [hp]. */
private fun aThunderingCompanion(level: Int = 1, hp: Int? = null, spent: Actor.Spent = Actor.Spent.Nothing) =
    aCompanion(pregen = SRD_WIZARD, build = aThunderingWizardsBuild(level), hp = hp, spent = spent)

/** The wizard companion knowing Thunderwave with Fire Bolt its only cantrip. */
private fun aBoltingCompanion() = aCompanion(pregen = SRD_WIZARD, build = aThunderingWizardsBuildWithFireBoltOnly())

/** The wizard companion's turn on 5,5 among [others], the cleric player far off. */
private fun theWizardAmong(vararg others: Pair<Actor, Square>, wizard: Actor = aThunderingCompanion()) =
    anArena(wizard to Square(5, 5), *others, thePlayer(SRD_CLERIC) to Square(20, 20))

/** A goblin numbered [number] on [square], at [hp]. */
private fun goblin(number: Int, square: Square, hp: Int = 10) = aGoblin(goblinNumbered(number), hp = hp) to square

/** A cleric companion, `f2`, on [square], at [hp]. */
private fun aFriendOn(square: Square, hp: Int? = null) = aCompanion(ActorId("f2"), pregen = SRD_CLERIC, hp = hp) to square

/** Three goblins in a row two squares north of the wizard, the friend among them on 5,4 when one is given. */
private fun threeGoblinsNorth(vararg friend: Pair<Actor, Square>, wizard: Actor = aThunderingCompanion()) =
    theWizardAmong(goblin(1, Square(4, 3)), goblin(2, Square(5, 3)), goblin(3, Square(6, 3)), *friend, wizard = wizard)

class ThunderwaveWorthTest {
    @Test
    fun `thunderwave at a lone goblin is worth the share of it likely lost, less the slot`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(5, 3)))
        val expected = 1.7151750000000001

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin on 3 hit points is worth only what it has left`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(5, 3), hp = 3))
        val expected = 1.2705000000000004

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two goblins in the cube are worth both`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(5, 3)), goblin(2, Square(6, 2)))
        val expected = 3.6323925550366916

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with the level 2 slot it is worth its third d8 less the dearer slot`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(5, 3)), goblin(2, Square(6, 2)), wizard = aThunderingCompanion(level = 3, hp = 20))
        val expected = listOf(3.460099533022015, 4.12509906604403)

        // When
        val actual = listOf(AIMED, AIMED.copy(slot = Spell.Level.of(2))).map { fight.worthOfTheTurns(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind a friend is worth nothing, as the rules aim where they catch no one`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(5, 3)), aFriendOn(Square(5, 4)))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two goblins beside a friend are worth the one the rules catch away from it`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(5, 3)), goblin(2, Square(6, 3)), aFriendOn(Square(4, 4)))
        val expected = 1.0741500000000002

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three goblins with a friend among them are worth less for the friend caught`() {
        // Given
        val fight = threeGoblinsNorth(aFriendOn(Square(5, 4)))
        val expected = 1.1126023547891888

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend on 3 hit points caught costs more than the three goblins gain`() {
        // Given
        val fight = threeGoblinsNorth(aFriendOn(Square(5, 4), hp = 3))
        val expected = -0.225225

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying friend caught costs nothing`() {
        // Given
        val fight = threeGoblinsNorth(aFriendOn(Square(5, 4), hp = 0))
        val expected = 6.457708248832556

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's round is its thunderwave's on a goblin, twice over from two goblins on, and none with no slot left`() {
        // Given
        val table = listOf(
            "one goblin" to (theWizardAmong(goblin(1, Square(5, 3))) to 7.199999999999999),
            "two goblins" to (theWizardAmong(goblin(1, Square(5, 3)), goblin(2, Square(6, 2))) to 14.399999999999999),
            "three goblins" to (theWizardAmong(goblin(1, Square(5, 3)), goblin(2, Square(6, 2)), goblin(3, Square(4, 2))) to 14.399999999999999),
            "a goblin far off" to (theWizardAmong(goblin(1, Square(25, 25))) to 7.199999999999999),
            "no slot left" to (
                theWizardAmong(goblin(1, Square(5, 3)), goblin(2, Square(6, 2)), wizard = aThunderingCompanion(spent = slotsSpent(1 to 2))) to
                    3.1762500000000005
                ),
        )
        val expected = table.map { (name, row) -> name to row.second }

        // When
        val actual = table.map { (name, row) -> name to row.first.threatOf(ALLY) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard casts thunderwave at two goblins`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(5, 3)), goblin(2, Square(6, 2)))
        val expected = Option.Id("$THUNDERWAVE_KEY|aim")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard casts fire bolt at a goblin behind a friend`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(5, 3)), aFriendOn(Square(5, 4)), wizard = aBoltingCompanion())
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard casts fire bolt rather than catch a friend on 3 hit points`() {
        // Given
        val fight = threeGoblinsNorth(aFriendOn(Square(5, 4), hp = 3), wizard = aBoltingCompanion())
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard never aims it where a friend is caught for every two goblins, worth what it may be`() {
        // Given: the friend of 40 Hit Points makes the cast worth 2.10, more than any cantrip
        val fight = theWizardAmong(goblin(1, Square(5, 3)), goblin(2, Square(5, 2)), aFriendOn(Square(5, 4), hp = 40), wizard = aBoltingCompanion())
        val expected = Option.Id("spell:srd52:spell/fire-bolt|g1")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend dealing less than an average goblin costs as much as one`() {
        // Given: the friend carries nothing, so it deals only its Unarmed Strike
        val fight = threeGoblinsNorth(aCompanion(ActorId("f2"), carrying = emptyList()) to Square(5, 4))
        val expected = 3.8863811025408355

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }
}
