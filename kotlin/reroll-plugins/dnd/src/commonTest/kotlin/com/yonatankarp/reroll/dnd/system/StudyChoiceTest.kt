package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Whom the player may Study with its action: each foe still standing that the party knows of, in the fight's order,
// with the skill its creature type calls for: Arcana for a goblin (Fey), Nature for a giant fly (a Beast), Religion for
// an avatar of death (Undead), and History for a foe whose stat block prints no type. The player on 5,5, its turn first.

private val FLY = ActorId("fly")

/** The Study options the turn going on offers. */
private fun DndState.studies(): List<Option> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.filter { it.id.value.startsWith("tactic:study") }

class StudyChoiceTest {
    @Test
    fun `each foe is studied with the skill of its creature type, in the fight's order`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin() to Square(5, 1), aGoblin(FLY, statBlock = GIANT_FLY) to Square(9, 9),
            aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH) to Square(9, 1),
        )
        val expected = listOf(studyOption(GOBLIN), studyOption(FLY, "Nature"), studyOption(AVATAR, "Religion"))

        // When
        val actual = fight.studies()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe whose stat block prints no creature type is studied with history`() {
        // Given
        val fight = anArena(thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin(statBlock = testMonster("untyped")) to Square(5, 1))
        val expected = listOf(studyOption(GOBLIN, "History"))

        // When
        val actual = fight.studies()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin down is not studied, the one standing is`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin(hp = 0) to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 1),
        )
        val expected = listOf(studyOption(GOBLIN_2))

        // When
        val actual = fight.studies()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that hid can still be studied`() {
        // Given
        val fight = anArena(thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin(effects = hiding(GOBLIN)) to Square(5, 1))
        val expected = listOf(studyOption(GOBLIN))

        // When
        val actual = fight.studies()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in fog the fighter may study only the goblin it sees, not the one behind the wall`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1), aGoblin(GOBLIN_2) to Square(3, 1),
        )
        val expected = listOf(studyOption(GOBLIN_2))

        // When
        val actual = fight.studies()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent the cleric may study no one`() {
        // Given
        val cleric = thePlayer(SRD_CLERIC).copy(budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val fight = anArena(cleric to Square(5, 5), aGoblin() to Square(5, 1))
        val expected = emptyList<Option>()

        // When
        val actual = fight.studies()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion, played by the party's policy, is offered no study`() {
        // Given
        val fight = anArena(aCompanion(pregen = SRD_CLERIC) to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(6, 5), aGoblin() to Square(5, 1))
        val expected = emptyList<Option>()

        // When
        val actual = fight.studies()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally is no one to study, only the goblin`() {
        // Given
        val fight = anArena(thePlayer(SRD_CLERIC) to Square(5, 5), anAlly() to Square(6, 5), aGoblin() to Square(5, 1))
        val expected = listOf(studyOption(GOBLIN))

        // When
        val actual = fight.studies()

        // Then
        assertEquals(expected, actual)
    }
}
