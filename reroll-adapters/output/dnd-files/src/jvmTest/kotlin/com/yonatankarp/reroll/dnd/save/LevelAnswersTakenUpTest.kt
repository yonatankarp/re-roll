package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.feature.GRAPPLER
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A level's answers kept in a save are taken up again as the rules asked them: once its pick is answered, each answer
// must be a pick the level offered where it stood, and no more than it asks, so a hand-edited save cannot give more
// than the level does. The hero is on its third level of the improving Fighter, Strength 19, going up to the fourth,
// which asks a general feat, the feat's increases, then a weapon's mastery.

private val ASI = CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT)

// The level asked [choice], offering [pick] alone, after [answered]: kept in a save, taken up again, and its pick
// answered as the rules run it.
private fun takenUpAndAnswered(
    answered: List<CharacterBuild.Answer>,
    choice: CharacterClass.Choice,
    pick: Pick,
    nth: Int = 0,
    hero: CharacterBuild = AN_IMPROVING_HERO,
): LevelChoice? {
    val asked = LevelChoice(ActorId.PLAYER, answered, Level.of(4), choice, listOf(pick), nth)
    val loaded = (dndSaves.read(dndSaves.write(waitingOn(asked))) as SaveFormat.Read.Saved).save.waitingOn().single()
    return DndSystem(THE_RULEBOOK_WITH_INVOCATIONS).levelAsked(loaded.answered(loaded.options.single().id), aRunOfTheHero(hero))
}

// What the rules' tactics suggest for the level asked [choice], offering [pick] alone, after [answered], of the hero.
private fun suggestedFor(answered: List<CharacterBuild.Answer>, choice: CharacterClass.Choice, pick: Pick, nth: Int = 0): Option.Id? {
    val asked = LevelChoice(ActorId.PLAYER, answered, Level.of(4), choice, listOf(pick), nth)
    val decision = Decision<DndFrame, DndResume>(asked.key, ActorId.PLAYER, asked.prompt, asked.options, asked)
    return DndSystem(THE_RULEBOOK_WITH_INVOCATIONS).tactical(decision, aRunOfTheHero(), noDice())
}

// How the level's Hit Points are taken after [answered], asked of the hero in a run that asks each time: kept in a save,
// taken up again, and answered with the fixed value as the rules run it.
private fun hitPointsTakenUpAndAnswered(answered: List<CharacterBuild.Answer>): LevelChoice? {
    val read = dndSaves.read(dndSaves.write(aSaveHolding(resumes = listOf(HitPointsChoice(ActorId.PLAYER, answered)))))
    val loaded = (read as SaveFormat.Read.Saved).save.log.single().events
        .mapNotNull { ((it as? Happened.OfRun)?.event as? RunEvent.FramePushed)?.frame as? Stacked.Waiting }
        .firstNotNullOf { it.decision.resume as? HitPointsChoice }
    return DndSystem(THE_RULEBOOK_WITH_INVOCATIONS).levelAsked(loaded.answered(HitPointsChoice.AVERAGE), aRunOfTheHero(levelUpHp = LevelUpHp.Ask))
}

// What the rules say when a level's [answers] are not those it asks.
private fun notAsked(answers: List<CharacterBuild.Answer>) = "player's level answers are not the picks it asks in turn: $answers"

class LevelAnswersTakenUpTest {
    @Test
    fun `ability score improvement answered twice is refused`() {
        // Given
        val answered = listOf(
            feats(ABILITY_SCORE_IMPROVEMENT), feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Constitution to 1),
            increase(Ability.Constitution to 1), increase(Ability.Wisdom to 1),
        )
        val expected = notAsked(answered + increase(Ability.Dexterity to 1))

        // When
        val actual = assertFailsWith<Refusal> { takenUpAndAnswered(answered, ASI, Pick.Increase(Ability.Dexterity), nth = 1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mastery past the one the level asks is refused`() {
        // Given
        val answered = listOf(
            feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Constitution to 1), increase(Ability.Wisdom to 1), weaponMastery("dagger"),
        )
        val expected = notAsked(answered + CharacterBuild.Answer.WeaponMastery(setOf(SrdItems.mace)))

        // When
        val actual = assertFailsWith<Refusal> {
            takenUpAndAnswered(answered, CharacterClass.Choice.WeaponMastery(1), Pick.Mastery(SrdItems.mace))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappler's increase of an ability it doesn't raise is refused`() {
        // Given
        val answered = listOf(feats(GRAPPLER), increase(Ability.Wisdom to 1))
        val expected = notAsked(answered + CharacterBuild.Answer.WeaponMastery(setOf(SrdItems.dagger)))

        // When
        val actual = assertFailsWith<Refusal> {
            takenUpAndAnswered(answered, CharacterClass.Choice.WeaponMastery(1), Pick.Mastery(SrdItems.dagger))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase capped at 30 is refused`() {
        // Given
        val answered = listOf(feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Constitution to 1, cap = CharacterBuild.Answer.Abilities.Cap.Thirty))
        val expected = notAsked(answered + increase(Ability.Dexterity to 1))

        // When
        val actual = assertFailsWith<Refusal> { takenUpAndAnswered(answered, ASI, Pick.Increase(Ability.Dexterity), nth = 1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one increase raising two abilities is refused`() {
        // Given
        val answered = listOf(feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Constitution to 1, Ability.Wisdom to 1))
        val expected = notAsked(answered + increase(Ability.Dexterity to 1))

        // When
        val actual = assertFailsWith<Refusal> { takenUpAndAnswered(answered, ASI, Pick.Increase(Ability.Dexterity), nth = 1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase answered before any feat is refused`() {
        // Given
        val answered = listOf(increase(Ability.Constitution to 1))
        val expected = notAsked(answered + feats(ABILITY_SCORE_IMPROVEMENT))

        // When
        val actual = assertFailsWith<Refusal> {
            takenUpAndAnswered(answered, CharacterClass.Choice.GeneralFeat(GENERAL_FEATS), Pick.GeneralFeat(ABILITY_SCORE_IMPROVEMENT))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase asked for a feat not taken is refused`() {
        // Given
        val answered = listOf(feats(GRAPPLER), increase(Ability.Strength to 1))
        val expected = notAsked(answered + increase(Ability.Dexterity to 1))

        // When
        val actual = assertFailsWith<Refusal> { takenUpAndAnswered(answered, ASI, Pick.Increase(Ability.Dexterity)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second feat's increase is asked when the first's has no ability below 20 to raise`() {
        // Given
        val twiceImproving = characterClass(
            "srd52:class/twice-improving",
            choices = mapOf(Level.of(4) to listOf(CharacterClass.Choice.GeneralFeat(GENERAL_FEATS), CharacterClass.Choice.GeneralFeat(GENERAL_FEATS))),
        )
        val hero = buildOf(abilityScores(strength = 20, dexterity = 20), levels = levels(twiceImproving, 3)).built()
        val expected = ASI to 0

        // When
        val actual = DndSystem(THE_RULEBOOK_WITH_INVOCATIONS)
            .levelAsked(DndFrame.BuildStep(ActorId.PLAYER, listOf(feats(GRAPPLER), feats(ABILITY_SCORE_IMPROVEMENT))), aRunOfTheHero(hero))
            ?.let { it.choice to it.nth }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a first answer the level never offered is refused, the answers after it fitting`() {
        // Given
        val answered = listOf(feats(GRAPPLER))
        val tooWeakToGrapple = buildOf(abilityScores(), levels = levels(AN_IMPROVING_FIGHTER, 3)).built()
        val expected = notAsked(answered + increase(Ability.Strength to 1))

        // When
        val actual = assertFailsWith<Refusal> {
            takenUpAndAnswered(answered, CharacterClass.Choice.AbilityIncrease(GRAPPLER), Pick.Increase(Ability.Strength), hero = tooWeakToGrapple)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points taken after a mastery past the one the level asks are refused`() {
        // Given
        val answered = listOf(
            feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Constitution to 1), increase(Ability.Wisdom to 1),
            weaponMastery("dagger"), weaponMastery("mace"),
        )
        val expected = notAsked(answered)

        // When
        val actual = assertFailsWith<Refusal> { hitPointsTakenUpAndAnswered(answered) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's pick for answers the level never asked is refused, so no suggestion comes back`() {
        // Given
        val answered = listOf(feats(ABILITY_SCORE_IMPROVEMENT), feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Constitution to 1))
        val expected = notAsked(answered)

        // When
        val actual = assertFailsWith<Refusal> { suggestedFor(answered, ASI, Pick.Increase(Ability.Dexterity), nth = 1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's pick the stored picks don't offer is refused, so no suggestion comes back`() {
        // Given
        val expected = "player is not offered ${Pick.Increase(Ability.Strength)}"

        // When
        val actual = assertFailsWith<Refusal> {
            suggestedFor(listOf(feats(ABILITY_SCORE_IMPROVEMENT)), ASI, Pick.Increase(Ability.Dexterity))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's pick where the stored answers already finish the level is refused, so no suggestion comes back`() {
        // Given
        val answered = listOf(
            feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Constitution to 1), increase(Ability.Wisdom to 1), weaponMastery("dagger"),
        )
        val expected = "player has no pick ahead"

        // When
        val actual = assertFailsWith<Refusal> {
            suggestedFor(answered, CharacterClass.Choice.WeaponMastery(1), Pick.Mastery(SrdItems.mace))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
