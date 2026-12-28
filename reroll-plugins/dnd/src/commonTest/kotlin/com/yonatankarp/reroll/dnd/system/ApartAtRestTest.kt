package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.gold
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A member of the party set apart is not there to rest with it, find its gold or cast for it: the fighter pregen hurt
// to 3 of 12 Hit Points, and its ally, a fighter at 5 of 12 with its Hit Die spent.

private val PLAYER = ActorId.PLAYER

/** The hurt fighter and its hurt ally, out of a fight. */
private fun theHurtFighters(): DndState = aRunAs(SRD_FIGHTER).withPlayerAt(3).joinedBy(fighter(ALLY, hp = 5).copy(spent = hitDiceSpent(1)))

/** Each member's Hit Points once a Long Rest has run its course. */
private fun DndState.afterALongRest(): Map<ActorId, Int> =
    after(running(DndFrame.FinishRest(Rest.Long, restStart()), seeded("rest")).events).actors.mapValues { it.value.hp }

/** The frames a Long Rest runs once it has run its course. */
private fun DndState.framesAfterALongRest(): List<DndFrame> =
    running(DndFrame.FinishRest(Rest.Long, restStart()), seeded("rest")).framesRun()

class ApartAtRestTest {
    @Test
    fun `the player's character is asked to change its prepared spells after a long rest it took`() {
        // Given
        val expected = listOf<DndFrame>(DndFrame.PrepareStep(PLAYER, DndFrame.PrepareStep.Reason.LongRest))

        // When
        val actual = theHurtFighters().framesAfterALongRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character set apart is not asked to change its prepared spells after the party's long rest`() {
        // Given
        val expected = emptyList<DndFrame>()

        // When
        val actual = theHurtFighters().withApart(PLAYER).framesAfterALongRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character at 0 hit points is not asked to change its prepared spells after the party's long rest`() {
        // Given
        val expected = emptyList<DndFrame>()

        // When
        val actual = theHurtFighters().withPlayerAt(0).framesAfterALongRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally set apart begins no rest`() {
        // Given
        val expected = setOf(PLAYER)

        // When
        val actual = theHurtFighters().withApart(ALLY).restStart().members.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest heals the fighter and leaves its ally set apart as hurt as it was`() {
        // Given
        val expected = mapOf(PLAYER to 12, ALLY to 5)

        // When
        val actual = theHurtFighters().withApart(ALLY).afterALongRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player's character set apart a short rest asks it nothing and goes on to the others`() {
        // Given
        val run = theHurtFighters().withApart(PLAYER)
        val expected = listOf<DndFrame>(DndFrame.CompanionsSpend(run.restStart()))

        // When
        val actual = run.running(DndFrame.ShortRestStep(run.restStart())).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp shows how a rest finds those not set apart alone`() {
        // Given
        val expected = listOf(
            RestStanding(PLAYER, RestStanding.Left(3, 12), RestStanding.Left(1, 1), listOf(CharacterClass.HitDie.D10), RestStanding.Left(0, 0)),
        )

        // When
        val actual = theHurtFighters().withApart(ALLY).restPreview(Rest.Short, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold for each member leaves out a member set apart`() {
        // Given: 5 gold pieces, and 10 for the fighter alone
        val expected = listOf(Occurrence.Own(DndEvent.TreasureFound(PLAYER, gold(15), emptyList(), emptyList())))

        // When
        val actual = theHurtFighters().withApart(ALLY).applying(DndEffect.Treasure(gold(5), emptyList(), goldEach = gold(10))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric ally set apart casts nothing for the hurt fighter`() {
        // Given
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = aRunAs(SRD_FIGHTER).withPlayerAt(3).joinedBy(aLevel1ClericCompanion()).withApart(ALLY).castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt fighter set apart is no one its cleric ally casts on`() {
        // Given
        val expected = listOf(listOf(ALLY), listOf(ALLY))

        // When
        val actual = aRunAs(SRD_FIGHTER).withPlayerAt(3).joinedBy(aLevel1ClericCompanion(hp = 2)).withApart(PLAYER)
            .castsBetweenFights(SRD_RULEBOOK).map { it.targets }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lone player's character set apart is the party, and begins a rest`() {
        // Given
        val expected = setOf(PLAYER)

        // When
        val actual = aRunAs(SRD_FIGHTER).withPlayerAt(3).withApart(PLAYER).restStart().members.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp shows a lone player's character set apart as it would one not apart`() {
        // Given
        val alone = aRunAs(SRD_FIGHTER).withPlayerAt(3)
        val expected = alone.restPreview(Rest.Short, SRD_RULEBOOK)

        // When
        val actual = alone.withApart(PLAYER).restPreview(Rest.Short, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold for each member counts a lone player's character set apart`() {
        // Given: 5 gold pieces, and 10 for the fighter alone
        val expected = listOf(Occurrence.Own(DndEvent.TreasureFound(PLAYER, gold(15), emptyList(), emptyList())))

        // When
        val actual = aRunAs(SRD_FIGHTER).withApart(PLAYER).applying(DndEffect.Treasure(gold(5), emptyList(), goldEach = gold(10))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt cleric ally set apart while the fighter is dead casts on itself as it would not apart`() {
        // Given
        val dead = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 0, deathSaves = Actor.DeathSaves(0, 3)) }.joinedBy(aLevel1ClericCompanion(hp = 2))
        val expected = dead.castsBetweenFights(SRD_RULEBOOK).map { it.targets }

        // When
        val actual = dead.withApart(ALLY).castsBetweenFights(SRD_RULEBOOK).map { it.targets }

        // Then
        assertEquals(expected, actual)
    }
}
