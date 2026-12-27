package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.CHROMATIC_ORB
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The player choosing where Chromatic Orb leaps ("the orb leaps to a different target of your choice within 30 feet of
// the target"). The wizard on 5,5 hits a goblin of 20 Hit Points on 5,1 (d20 15) of Acid, its d8s 2, 2 and 5 for 9; a
// leap's attack roll is a 14 and its dice 1, 2 and 3 for 6. Goblin 2 stands 10 feet from it on 7,1 with 20 Hit Points,
// goblin 3 10 feet off on 3,1 with 8.

/** The orb cast of Acid, every leap left to the player. */
private val ACID_ONLY: (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = { asked, _ ->
    if (asked.resume is ChooseOrbType) Option.Id(DamageType.Acid.name) else null
}

/** The orb cast of Acid and leaping to [target] when it is offered, every other leap left to the player. */
private fun leapingTo(target: ActorId): (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = { asked, state ->
    val leap = asked.resume as? ChooseLeap
    if (leap == null) ACID_ONLY(asked, state) else Option.Id(target.value).takeIf { target in leap.candidates }
}

private val GOBLIN_4 = ActorId("goblin-4")

private fun goblin(id: ActorId, hp: Int = 20) = aGoblin(id, hp = hp)

/** The goblin hit on 5,1 among [others]. */
private fun hitAmong(vararg others: Pair<Actor, Square>, wizard: Actor = anOrbWizard()) =
    theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1), *others, wizard = wizard)

private val TWO_IN_REACH = arrayOf(goblin(GOBLIN_2) to Square(7, 1), goblin(GOBLIN_3, hp = 8) to Square(3, 1))

private val ASKED_AFTER_THE_FIRST = ChooseLeap(ActorId.PLAYER, THE_ORB, Spell.Level.of(1), listOf(GOBLIN), DamageType.Acid, listOf(GOBLIN_3, GOBLIN_2))

class ChromaticOrbLeapChoiceTest {
    @Test
    fun `with two goblins in reach the player is asked where it leaps, the nearest and weakest first`() {
        // Given
        val fight = hitAmong(*TWO_IN_REACH)

        // When
        val actual = fight.played(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, answering = ACID_ONLY).asked

        // Then
        assertEquals(ASKED_AFTER_THE_FIRST, actual)
    }

    @Test
    fun `a goblin more than 30 feet from the one hit is not offered`() {
        // Given
        val fight = hitAmong(*TWO_IN_REACH, goblin(GOBLIN_4) to Square(12, 1))

        // When
        val actual = fight.played(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, answering = ACID_ONLY).asked

        // Then
        assertEquals(ASKED_AFTER_THE_FIRST, actual)
    }

    @Test
    fun `the goblin answered is the one the orb leaps to, though another is nearer or weaker`() {
        // Given
        val fight = hitAmong(*TWO_IN_REACH)
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 6))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3, answering = leapingTo(GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one goblin in reach the orb leaps to it unasked`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2) to Square(7, 1))
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 6))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3, answering = ACID_ONLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from a level 2 slot the second leap offers only goblins it has not struck`() {
        // Given: goblins 3 and 4 each 10 feet from goblin 2, the first 10 feet from the one hit, the second 20
        val fight = theOrbWizardAmong(
            aGoblin(hp = 20) to Square(5, 1), goblin(GOBLIN_2) to Square(7, 1), goblin(GOBLIN_3) to Square(7, 3),
            goblin(GOBLIN_4) to Square(9, 1), wizard = anOrbWizard(level = 3),
        )
        val expected = ChooseLeap(
            ActorId.PLAYER, THE_ORB, Spell.Level.of(2), listOf(GOBLIN, GOBLIN_2), DamageType.Acid, listOf(GOBLIN_3, GOBLIN_4),
        )

        // When
        val actual = fight.played(castingTheOrbAt(GOBLIN, slot = 2), 15, 2, 2, 5, 6, 14, 3, 3, 1, 2, answering = leapingTo(GOBLIN_2))
            .asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's orb is never asked where it leaps, going to the nearest and weakest`() {
        // Given
        val companion = fighter(ALLY).copy(build = wizardPregen(1, levelled = listOf(CHROMATIC_ORB)).built())
        val fight = anArena(companion to Square(5, 5), aGoblin(hp = 20) to Square(5, 1), *TWO_IN_REACH, anOrbWizard() to Square(9, 9))
        val casting = DndFrame.TakeAction(ALLY, TurnChoice.Use(THE_ORB, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)))
        val expected = null to listOf(GOBLIN, GOBLIN_3)

        // When
        val played = fight.played(casting, 15, 2, 2, 5, 14, 1, 2, 3)
        val actual = played.asked to played.events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.Damaged)?.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature not offered is refused`() {
        // When, then
        assertFailsWith<Refusal> { ASKED_AFTER_THE_FIRST.answered(Option.Id(GOBLIN.value)) }
    }

    @Test
    fun `the policy leaps to the first offered`() {
        // Given
        val fight = hitAmong(*TWO_IN_REACH)
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:leap:player", ActorId.PLAYER, "Where does the orb leap?", ASKED_AFTER_THE_FIRST.options, ASKED_AFTER_THE_FIRST)

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice())

        // Then
        assertEquals(Option.Id(GOBLIN_3.value), actual)
    }
}
