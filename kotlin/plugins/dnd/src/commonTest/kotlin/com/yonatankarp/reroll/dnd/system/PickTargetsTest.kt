package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Choosing whom a spell strikes, one at a time: Magic Missile's darts at the wizard's foes (any number at one), and
// Bless's creatures of the cleric's side (each once). Nothing is spent until it is cast. The caster on 5,5; goblin
// warriors on 5,4 (10 HP) and 6,4 (4 HP); the cleric's ally, a fighter with 12 HP, on 6,5.

private val PLAYER = ActorId.PLAYER

private fun theWizardFacingTwoGoblins(level: Int = 1) =
    anArena(aWizard(level) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2, hp = 4) to Square(6, 4))

private fun theClericBeside(ally: Pair<Actor, Square> = anAlly() to Square(6, 5)) =
    anArena(aCleric(1) to Square(5, 5), ally, aGoblin() to Square(5, 4))

private val BACK = Option(Option.Id("back"), "Choose something else")

private fun oneAt(foe: ActorId, hp: Int, aimed: Int = 0) =
    Option(Option.Id("+${foe.value}"), "One at ${foe.value} ($hp HP" + (if (aimed > 0) ", $aimed aimed" else "") + ")")

private fun oneBackFrom(foe: ActorId) = Option(Option.Id("-${foe.value}"), "Take one back from ${foe.value}")

private fun adding(who: ActorId, hp: Int) = Option(Option.Id("+${who.value}"), "Add ${who.value} ($hp HP)")

private fun removing(who: ActorId) = Option(Option.Id("-${who.value}"), "Remove ${who.value}")

private fun casting(key: String, picked: Int, of: Int) = Option(Option.Id("cast"), "Cast $key ($picked of $of)")

class PickTargetsTest {
    @Test
    fun `choosing where the darts go asks for the first of three, at either goblin, and spends nothing`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val choosing = castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.Choose(Spell.Resolution.Automatic.Targets.Darts(3)))
        val expected = Played(
            emptyList(),
            fight,
            PickTargets(
                PLAYER, MAGIC_MISSILE_ID, null,
                listOf(PickTargets.Candidate(GOBLIN, 10), PickTargets.Candidate(GOBLIN_2, 4)), 3, true, emptyList(),
            ),
        )

        // When
        val actual = fight.played(choosing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first dart is asked for by the spell, how many it has and none picked`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(
            "dnd5.5e:targets:player:1|$MAGIC_MISSILE_KEY|3|",
            "$MAGIC_MISSILE_KEY: choose where each of 3 goes (0 of 3).",
        )

        // When
        val asked = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID))
        val actual = listOf(asked.id, asked.prompt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no dart aimed each goblin may take one`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(oneAt(GOBLIN, 10), oneAt(GOBLIN_2, 4), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with a dart aimed at it may take another, or give it back, and the spell waits for every dart`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(oneAt(GOBLIN, 10), oneAt(GOBLIN_2, 4, aimed = 1), oneBackFrom(GOBLIN_2), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every dart aimed it may be cast, or a dart taken back`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(casting(MAGIC_MISSILE_KEY, 3, 3), oneBackFrom(GOBLIN), oneBackFrom(GOBLIN_2), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2, GOBLIN_2, GOBLIN))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a level 2 slot there are four darts to aim`() {
        // Given
        val fight = theWizardFacingTwoGoblins(level = 3)
        val expected = listOf(
            "dnd5.5e:targets:player:1|$MAGIC_MISSILE_KEY|4|goblin,goblin,goblin",
            "$MAGIC_MISSILE_KEY: choose where each of 4 goes (3 of 4).",
        )

        // When
        val asked = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN, GOBLIN, GOBLIN), slot = 2))
        val actual = listOf(asked.id, asked.prompt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adding a dart asks again with it aimed`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val asked = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2)))
        val expected = choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2, GOBLIN))

        // When
        val actual = asked.answered(Option.Id("+goblin"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking a dart back takes the last one aimed at that goblin`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val asked = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2, GOBLIN, GOBLIN_2)))
        val expected = choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2, GOBLIN))

        // When
        val actual = asked.answered(Option.Id("-goblin-2"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting with every dart aimed casts at those picked, in the order picked`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val asked = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2, GOBLIN, GOBLIN_2)))
        val expected = DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, null, listOf(GOBLIN_2, GOBLIN, GOBLIN_2))

        // When
        val actual = asked.answered(Option.Id("cast"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting before every dart is aimed is refused`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val asked = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2)))
        val expected = "Not a choice of target now: cast"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { asked.resume.answered(Option.Id("cast")) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing something else turns back to the turn with nothing done`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val asked = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN_2)))
        val expected = Played(emptyList<Occurrence<DndEvent>>(), fight)

        // When
        val actual = fight.played(asked.answered(BACK.id))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless may go to the cleric itself or its ally`() {
        // Given
        val fight = theClericBeside()
        val expected = listOf(
            "dnd5.5e:targets:player:1|$BLESS_KEY|3|",
            "$BLESS_KEY: choose up to 3 targets (0 of 3).",
        )

        // When
        val asked = fight.askedBy(choosingTargets(BLESS_ID))
        val actual = listOf(asked.id, asked.prompt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no one picked the cleric and its ally may be added`() {
        // Given
        val fight = theClericBeside()
        val expected = listOf(adding(PLAYER, 10), adding(ALLY, 12), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(BLESS_ID)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once one is picked bless may be cast, and the one picked removed but not added again`() {
        // Given
        val fight = theClericBeside()
        val expected = listOf(casting(BLESS_KEY, 1, 3), removing(PLAYER), adding(ALLY, 12), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(BLESS_ID, listOf(PLAYER))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `removing one picked asks again without it`() {
        // Given
        val fight = theClericBeside()
        val asked = fight.askedBy(choosingTargets(BLESS_ID, listOf(PLAYER, ALLY)))
        val expected = choosingTargets(BLESS_ID, listOf(ALLY))

        // When
        val actual = asked.answered(Option.Id("-player"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 30 feet off may be blessed`() {
        // Given
        val fight = theClericBeside(anAlly() to Square(5, 11))
        val expected = listOf(adding(PLAYER, 10), adding(ALLY, 12), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(BLESS_ID)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 40 feet off may not`() {
        // Given
        val fight = theClericBeside(anAlly() to Square(5, 13))
        val expected = listOf(adding(PLAYER, 10), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(BLESS_ID)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally may be blessed`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 0) to Square(6, 5))
        val expected = listOf(adding(PLAYER, 10), adding(ALLY, 0), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(BLESS_ID)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead ally may not`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 0, failures = 3) to Square(6, 5))
        val expected = listOf(adding(PLAYER, 10), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(BLESS_ID)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules' own policy adds the ally the cleric has not yet blessed`() {
        // Given
        val fight = theClericBeside()
        val asked = fight.askedBy(choosingTargets(BLESS_ID, listOf(PLAYER)))
        val expected = Option.Id("+ally")

        // When
        val actual = ARENA_RULES.decidePolicy(asked, fight, ScriptedDice(emptyList()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally behind total cover may not be blessed`() {
        // Given
        val fight = anArena(
            aCleric(1) to Square(1, 2), anAlly() to Square(5, 2), aGoblin() to Square(1, 8), terrain = A_WALL_BETWEEN,
        )
        val expected = listOf(adding(PLAYER, 10), BACK)

        // When
        val actual = fight.askedBy(choosingTargets(BLESS_ID)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 1 slots spent the wizard aims four darts with the slot it would spend`() {
        // Given
        val fight = anArena(aWizard(3, slotsSpent(1 to 4)) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = "dnd5.5e:targets:player:1|$MAGIC_MISSILE_KEY|4|"

        // When
        val actual = fight.askedBy(choosingTargets(MAGIC_MISSILE_ID)).id

        // Then
        assertEquals(expected, actual)
    }
}
