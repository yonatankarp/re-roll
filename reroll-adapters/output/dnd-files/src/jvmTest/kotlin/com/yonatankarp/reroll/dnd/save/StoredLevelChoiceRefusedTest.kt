package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A level choice kept in a save names who goes up, and a hand-edited save can name someone the run cannot take a
// level for: answered, or asked what a companion would pick, it is refused, never a crash.

private val SOMEONE_GONE = ActorId("companion-9")

private val ASKED_A_FEAT = CharacterClass.Choice.GeneralFeat(GENERAL_FEATS)

// The fourth level's feat asked of [actor], kept in a save and taken up again.
private fun aFeatAskedOf(actor: ActorId): LevelChoice {
    val asked = LevelChoice(actor, emptyList(), Level.of(4), ASKED_A_FEAT, listOf(Pick.GeneralFeat(ABILITY_SCORE_IMPROVEMENT)))
    return (dndSaves.read(dndSaves.write(waitingOn(asked))) as SaveFormat.Read.Saved).save.waitingOn().single()
}

// The feat asked of [actor], taken up and answered as the rules run it in [run].
private fun answeredIn(run: DndState, actor: ActorId = ActorId.PLAYER): LevelChoice? {
    val loaded = aFeatAskedOf(actor)
    return DndSystem(THE_RULEBOOK_WITH_INVOCATIONS).levelAsked(loaded.answered(loaded.options.single().id), run)
}

// What the rules' tactics suggest for the feat asked of [actor], kept in a save and taken up again, in [run].
private fun suggestedIn(run: DndState, actor: ActorId = ActorId.PLAYER) {
    val asked = aFeatAskedOf(actor)
    val decision = Decision<DndFrame, DndResume>(asked.key, actor, asked.prompt, asked.options, asked)
    val _ = DndSystem(THE_RULEBOOK_WITH_INVOCATIONS).tactical(decision, run, noDice())
}

// A run whose player has not chosen a character.
private fun aRunWithNoCharacter(): DndState = DndState(
    listOf(
        Actor(
            ActorId.PLAYER, Actor.Side.Party, 0, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null,
            heroicInspiration = false, monster = null,
        ),
    ),
)

/** The improving Fighter at its twentieth level, the last there is. */
private val A_HERO_AT_THE_TOP: CharacterBuild = buildOf(abilityScores(strength = 19), levels = levels(AN_IMPROVING_FIGHTER, 20)).built()

class StoredLevelChoiceRefusedTest {
    @Test
    fun `a level choice kept for someone not in the run is refused when answered`() {
        // Given
        val run = aRunOfTheHero()
        val expected = "${SOMEONE_GONE.value} is not in the run to go up a level"

        // When
        val actual = assertFailsWith<Refusal> { answeredIn(run, SOMEONE_GONE) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level choice kept for a player with no character is refused when answered`() {
        // Given
        val run = aRunWithNoCharacter()
        val expected = "${ActorId.PLAYER.value} has no character to advance"

        // When
        val actual = assertFailsWith<Refusal> { answeredIn(run) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level choice kept for a hero at the last level there is is refused when answered`() {
        // Given
        val run = aRunOfTheHero(A_HERO_AT_THE_TOP)
        val expected = "${ActorId.PLAYER.value} can't go up a level in ${AN_IMPROVING_FIGHTER.id}"

        // When
        val actual = assertFailsWith<Refusal> { answeredIn(run) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's pick for someone not in the run is refused, so no suggestion comes back`() {
        // Given
        val run = aRunOfTheHero()
        val expected = "${SOMEONE_GONE.value} is not in the run to go up a level"

        // When
        val actual = assertFailsWith<Refusal> { suggestedIn(run, SOMEONE_GONE) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's pick for a hero at the last level there is is refused, so no suggestion comes back`() {
        // Given
        val run = aRunOfTheHero(A_HERO_AT_THE_TOP)
        val expected = "${ActorId.PLAYER.value} can't go up a level in ${AN_IMPROVING_FIGHTER.id}"

        // When
        val actual = assertFailsWith<Refusal> { suggestedIn(run) }.message

        // Then
        assertEquals(expected, actual)
    }
}
