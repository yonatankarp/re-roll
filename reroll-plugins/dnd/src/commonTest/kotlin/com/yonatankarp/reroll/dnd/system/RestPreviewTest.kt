package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a rest comes to for each of the party, as the rules work it out for the camp: Corin Vale, the wizard pregen, at 3
// of 8 HP with its Hit Die and a first-level slot spent, and Hollis Brand, the fighter pregen, at 5 of 12 HP with its
// Hit Die spent.

private val PLAYER = ActorId.PLAYER

/** The wizard at 3 HP, its Hit Die and a first-level slot spent. */
private fun aHurtWizard(): DndState = aRunAs(SRD_WIZARD).withPlayer {
    it.copy(hp = 3, spent = Actor.Spent(mapOf(Actor.Resource.HitDice to 1, Actor.Resource.SpellSlot(1) to 1)))
}

/** The wizard as above, with the fighter as its ally at 5 HP, its Hit Die spent. */
private fun aHurtParty(): DndState = aHurtWizard().joinedBy(fighter(ALLY, hp = 5).copy(spent = hitDiceSpent(1)))

private fun corin(hp: Int, hitDice: Int, slots: Int) =
    RestStanding(PLAYER, RestStanding.Left(hp, 8), RestStanding.Left(hitDice, 1), listOf(CharacterClass.HitDie.D6), RestStanding.Left(slots, 2))

private fun hollis(hp: Int, hitDice: Int) =
    RestStanding(ALLY, RestStanding.Left(hp, 12), RestStanding.Left(hitDice, 1), listOf(CharacterClass.HitDie.D10), RestStanding.Left(0, 0))

class RestPreviewTest {
    @Test
    fun `a short rest finds each member as it starts, with the hit dice and slots it has left`() {
        // Given
        val expected = listOf(corin(hp = 3, hitDice = 0, slots = 1), hollis(hp = 5, hitDice = 0))

        // When
        val actual = aHurtParty().restPreview(Rest.Short, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest brings each member back to its hit points, every hit die and every spell slot`() {
        // Given
        val expected = listOf(corin(hp = 8, hitDice = 1, slots = 2), hollis(hp = 12, hitDice = 1))

        // When
        val actual = aHurtParty().restPreview(Rest.Long, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest's preview leaves a member at 0 hit points where it stands`() {
        // Given
        val party = aHurtWizard().joinedBy(fighter(ALLY, hp = 0, successes = 3).copy(spent = hitDiceSpent(1)))
        val expected = listOf(corin(hp = 8, hitDice = 1, slots = 2), hollis(hp = 0, hitDice = 0))

        // When
        val actual = party.restPreview(Rest.Long, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest's preview is where the rest itself leaves the party`() {
        // Given
        val party = aHurtParty()
        val expected = party.after(party.running(DndFrame.FinishRest(Rest.Long, party.restStart())).events).restPreview(Rest.Short, SRD_RULEBOOK)

        // When
        val actual = party.restPreview(Rest.Long, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player comes first, and a dead member and foes, one with a character, are left out`() {
        // Given
        val rival = Actor(
            ActorId("rival"), Actor.Side.Enemy, 12, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            build = SRD_FIGHTER.build, heroicInspiration = false, monster = null,
        )
        val state = DndState(listOf(fighter(ALLY, hp = 5).copy(spent = hitDiceSpent(1)), aHurtWizard().player))
            .joinedBy(fighter(ActorId("dead"), hp = 0, failures = 3), goblin(hp = 3), rival)
        val expected = listOf(PLAYER, ALLY)

        // When
        val actual = state.restPreview(Rest.Long, SRD_RULEBOOK).map { it.member }

        // Then
        assertEquals(expected, actual)
    }
}
