package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The party goes up a level together: every living member whose class has data for its next level, the companions
// at once by the policy, then the player, who is asked.
class PartyAdvanceTest {
    @Test
    fun `the player alone is sent to answer its level`() {
        // Given
        val party = aPartyOf(thePlayerAsPregen(SRD_FIGHTER))
        val expected = listOf(Next.Run(DndFrame.BuildStep(ActorId.PLAYER, emptyList())))

        // When
        val actual = THE_RULES.runFrame(DndFrame.AdvanceParty, party, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion goes up at once and before the player`() {
        // Given
        val party = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), aCompanionPlaying(SRD_WIZARD.build))
        val expected = listOf(
            Occurrence.Own(DndEvent.CharacterAdvanced(ALLY, level(WIZARD, expertise(Skill.Investigation)), 14)),
            Occurrence.Told(NarrativeEvent.LevelGained(ALLY)),
            Occurrence.Own(DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER), 20)),
            Occurrence.Told(NarrativeEvent.LevelGained(ActorId.PLAYER)),
        )

        // When
        val actual = party.playingOut(DndFrame.AdvanceParty, seeded("a")).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying companion goes up too, gaining the level's hit points and keeping its death saves`() {
        // Given
        val table = listOf(Actor.DeathSaves(1, 1), Actor.DeathSaves.Stable)
        val expected = table.map { 7 to it }

        // When
        val actual = table.map { saves ->
            val dying = aCompanionPlaying(SRD_ROGUE.build, hp = 0, deathSaves = saves)
            val after = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), dying).playingOut(DndFrame.AdvanceParty).state
            after.actors.getValue(ALLY).hp to after.actors.getValue(ALLY).deathSaves
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dead stay at their level`() {
        // Given
        val dead = listOf(
            aCompanionPlaying(SRD_ROGUE.build, hp = 0, deathSaves = Actor.DeathSaves(0, 3)),
            aCompanionPlaying(SRD_ROGUE.build, exhaustion = 6),
        )
        val expected = dead.map { listOf(ActorId.PLAYER) }

        // When
        val actual = dead.map { companion ->
            aPartyOf(thePlayerAsPregen(SRD_FIGHTER), companion).playingOut(DndFrame.AdvanceParty).advances.map { it.actor }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character whose class has no data for its next level stays where it is`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(aFighterOfAShortClass()))
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val result = THE_RULES.runFrame(DndFrame.AdvanceParty, party, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character at level 20 stays where it is`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(aFighterAtLevel20()))
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = THE_RULES.runFrame(DndFrame.AdvanceParty, party, noDice()).next

        // Then
        assertEquals(expected, actual)
    }
}
