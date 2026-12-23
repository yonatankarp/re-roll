package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.anAcolyte
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.fighterPregenThenWizard
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.levelsIn
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.wizardFirstLevel
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Arcane Recovery: as a Short Rest ends, a wizard's spent slots come back, the highest of level 5 or lower first, while
// their levels add up to no more than half its Wizard level rounded up; once between Long Rests, and only when a slot
// comes back. What is left spent is carried by the rest's own event.

private val ARCANE_RECOVERY_USED = Actor.Resource.of("arcane-recovery") to 1

/** The wizard pregen up to level 4, then Wizard levels up to level 11, the first with a level 6 slot. */
private val A_LEVEL_ELEVEN_WIZARD: CharacterBuild = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        wizardFirstLevel, level(WIZARD, expertise(Arcana)), level(WIZARD, spells(ACID_ARROW)),
        level(WIZARD, increase(Strength to 2)),
    ) + levels(WIZARD, 7),
).built()

/** An acolyte with two Cleric levels, then a Wizard level: slots of levels 1 and 2, and one Wizard level. */
private val A_CLERIC_TURNED_WIZARD: CharacterBuild = anAcolyte(levelsIn(CLERIC to 2, WIZARD to 1)).built()

/** The fighter pregen's level 1, then a Wizard level: Second Wind's two uses come before Arcane Recovery's one. */
private val A_FIGHTER_TURNED_WIZARD: CharacterBuild = fighterPregenThenWizard().built()

/** So much spent of each resource given, and nothing else. */
private fun spending(vararg spent: Pair<Actor.Resource, Int>) = Actor.Spent(spent.toMap())

private fun slot(level: Int) = Actor.Resource.SpellSlot(level)

/** What the player playing [build] still has spent once [rest] ends, having spent [spent] before it. */
private fun spentAfter(build: CharacterBuild, spent: Actor.Spent, rest: Rest = Rest.Short): Actor.Spent =
    aRunAs(SRD_WIZARD).withPlayer { it.copy(build = build, spent = spent) }.restedSpent(rest, ActorId.PLAYER)

/** What [member] still has spent once [rest] ends in this run. */
private fun DndState.restedSpent(rest: Rest, member: ActorId): Actor.Spent =
    running(DndFrame.FinishRest(rest, restStart())).events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
        .filterIsInstance<DndEvent.Rested>().single { it.actor == member }.spent

class ArcaneRecoveryTest {
    @Test
    fun `a level 1 wizard gets back one of its two level 1 slots and spends the use`() {
        // Given
        val expected = spending(slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(1).built(), spending(slot(1) to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 1 wizard with one slot spent gets it back`() {
        // Given
        val expected = spending(ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(1).built(), spending(slot(1) to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard with no slot spent keeps the use`() {
        // Given
        val expected = spending(Actor.Resource.HitDice to 1)

        // When
        val actual = spentAfter(wizardPregen(1).built(), spending(Actor.Resource.HitDice to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second short rest gives nothing back once the use is spent`() {
        // Given
        val expected = spending(slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(1).built(), spending(slot(1) to 1, ARCANE_RECOVERY_USED))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back the slots and the use`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(wizardPregen(1).built(), spending(slot(1) to 1, ARCANE_RECOVERY_USED), Rest.Long)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 2 wizard recovers one level of slots, half its level rounded up`() {
        // Given
        val expected = spending(slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(2).built(), spending(slot(1) to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 wizard gets back two level 1 slots`() {
        // Given
        val expected = spending(ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(3).built(), spending(slot(1) to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 wizard gets back its level 2 slot before its level 1 slots`() {
        // Given
        val expected = spending(slot(1) to 2, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(3).built(), spending(slot(2) to 1, slot(1) to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 wizard gets back only one of two level 2 slots`() {
        // Given
        val expected = spending(slot(2) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(3).built(), spending(slot(2) to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 wizard gets back two of three level 1 slots`() {
        // Given
        val expected = spending(slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(3).built(), spending(slot(1) to 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 wizard gets back its level 3 slot and nothing lower`() {
        // Given
        val expected = spending(slot(2) to 1, slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(5).built(), spending(slot(3) to 1, slot(2) to 1, slot(1) to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 wizard gets back a level 2 slot and then a level 1 slot`() {
        // Given
        val expected = spending(slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(5).built(), spending(slot(2) to 1, slot(1) to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 wizard gets back three of four level 1 slots`() {
        // Given
        val expected = spending(slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(wizardPregen(5).built(), spending(slot(1) to 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric with one wizard level passes over a level 2 slot for a level 1 slot`() {
        // Given
        val expected = spending(slot(2) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(A_CLERIC_TURNED_WIZARD, spending(slot(2) to 1, slot(1) to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric with one wizard level keeps the use when only a level 2 slot is spent`() {
        // Given
        val expected = spending(slot(2) to 1)

        // When
        val actual = spentAfter(A_CLERIC_TURNED_WIZARD, spending(slot(2) to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter turned wizard has one use, not second wind's two`() {
        // Given
        val expected = spending(slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(A_FIGHTER_TURNED_WIZARD, spending(slot(1) to 1, ARCANE_RECOVERY_USED))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter turned wizard gets back a use of second wind and its slot together`() {
        // Given
        val expected = spending(ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(A_FIGHTER_TURNED_WIZARD, spending(Actor.Resource.of("second-wind") to 1, slot(1) to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 11 wizard never gets back its level 6 slot but a level 5 and a level 1`() {
        // Given
        val expected = spending(slot(6) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = spentAfter(A_LEVEL_ELEVEN_WIZARD, spending(slot(6) to 1, slot(5) to 1, slot(1) to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 11 wizard keeps the use when only its level 6 slot is spent`() {
        // Given
        val expected = spending(slot(6) to 1)

        // When
        val actual = spentAfter(A_LEVEL_ELEVEN_WIZARD, spending(slot(6) to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion wizard recovers its slots as the party's short rest ends`() {
        // Given
        val companion = aCompanion(ALLY.value, wizardPregen(3).built(), hp = 20, spent = spending(slot(2) to 1, slot(1) to 1))
        val party = aRunAs(SRD_FIGHTER).joinedBy(companion)
        val expected = spending(slot(1) to 1, ARCANE_RECOVERY_USED)

        // When
        val actual = party.restedSpent(Rest.Short, ALLY)

        // Then
        assertEquals(expected, actual)
    }
}
