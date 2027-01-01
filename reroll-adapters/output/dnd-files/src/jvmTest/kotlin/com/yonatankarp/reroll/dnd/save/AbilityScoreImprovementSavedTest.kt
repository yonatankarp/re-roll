package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.feature.GRAPPLER
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

private val A_COMPANION = ActorId("companion-1")

/** The hero's second increase of Ability Score Improvement, asked after its first raised Strength from 19 to 20. */
private val THE_SECOND_INCREASE = LevelChoice(
    ActorId.PLAYER, listOf(feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Strength to 1)), Level.of(4),
    CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT),
    listOf(Ability.Dexterity, Ability.Constitution, Ability.Intelligence, Ability.Wisdom, Ability.Charisma).map(Pick::Increase),
    nth = 1,
)

/** Grappler's one increase, asked of the hero. */
private val GRAPPLERS_INCREASE = LevelChoice(
    ActorId.PLAYER, listOf(feats(GRAPPLER)), Level.of(4), CharacterClass.Choice.AbilityIncrease(GRAPPLER),
    listOf(Ability.Strength, Ability.Dexterity).map(Pick::Increase),
)

/** A fourth level of the Fighter taking Ability Score Improvement, +2 to Strength. */
private val A_LEVEL_IMPROVING_STRENGTH = level(
    AN_IMPROVING_FIGHTER, feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Strength to 1), increase(Ability.Strength to 1),
)

fun waitingOn(asked: LevelChoice) = aSaveHolding(resumes = listOf(asked))

/** The level choices this save waits on, in the order asked. */
fun DndSave.waitingOn(): List<LevelChoice> = log.single().events
    .mapNotNull { ((it as? Happened.OfRun)?.event as? RunEvent.FramePushed)?.frame as? Stacked.Waiting }
    .mapNotNull { it.decision.resume as? LevelChoice }

// The levels this save tells were taken, in the order taken.
private fun DndSave.advanced(): List<CharacterBuild.LevelEntry> = log.single().events
    .mapNotNull { ((it as? Happened.OfSystem)?.occurrence as? Occurrence.Own)?.event as? DndEvent.CharacterAdvanced }
    .map { it.entry }

/** The hero on its third level of the improving Fighter, Strength at 19. */
val AN_IMPROVING_HERO: CharacterBuild = buildOf(abilityScores(strength = 19), levels = levels(AN_IMPROVING_FIGHTER, 3)).built()

/** A run of the hero on [build] alone, its level's Hit Points taken as [levelUpHp] says. */
fun aRunOfTheHero(build: CharacterBuild = AN_IMPROVING_HERO, levelUpHp: LevelUpHp = LevelUpHp.Average): DndState {
    val hero = Actor(
        ActorId.PLAYER, Actor.Side.Party, 28, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0),
        Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build,
        heroicInspiration = false, monster = null,
    )
    return DndState(listOf(hero), levelUpHp = levelUpHp)
}

/** The level choice the rules ask next as they run [step] in [run]; none once the level asks nothing more. */
fun DndSystem.levelAsked(step: DndFrame, run: DndState = aRunOfTheHero()): LevelChoice? =
    runFrame(step, run, noDice()).next
        .filterIsInstance<Next.Ask<DndFrame, DndResume>>().firstNotNullOfOrNull { it.decision.resume as? LevelChoice }

// The JSON of [asked] waiting in a save, with [from] replaced by [to].
private fun theSaveWith(asked: LevelChoice, from: String, to: String): SavedText {
    val text = dndJsonSaves.write(waitingOn(asked)).text
    require(from in text) { "$from is not in the save" }
    return SavedText(text.replace(from, to))
}

// Ability Score Improvement and the feats a level asks, kept in a save: a level waiting between the two increases reads
// back with the second still to pick and the level's mastery after it, and a level taken reads back with its scores and feat; a
// feat the rules don't hold, or an increase offered of an ability the feat doesn't raise, is refused as damaged.
class AbilityScoreImprovementSavedTest {
    @Test
    fun `a level waiting between the two increases reads back as it was`() {
        // Given
        val save = waitingOn(THE_SECOND_INCREASE)
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndSaves.read(dndSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level read back between the increases asks the second, then the mastery, then nothing`() {
        // Given
        val save = waitingOn(THE_SECOND_INCREASE)
        val expected = listOf(
            CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT) to 1,
            CharacterClass.Choice.WeaponMastery(1) to 0,
            null,
        )

        // When
        val read = dndSaves.read(dndSaves.write(save))
        val loaded = (read as SaveFormat.Read.Saved).save.waitingOn().single()
        val rules = DndSystem(THE_RULEBOOK_WITH_INVOCATIONS)
        val second = rules.levelAsked(DndFrame.BuildStep(ActorId.PLAYER, loaded.answered))
        val mastery = second?.let { rules.levelAsked(it.answered(Option.Id("dexterity"))) }
        val actual = listOf(
            second?.let { it.choice to it.nth },
            mastery?.let { it.choice to it.nth },
            mastery?.let { rules.levelAsked(it.answered(it.options.first().id)) }?.let { it.choice to it.nth },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the feats a level asks read back as they were`() {
        // Given
        val save = waitingOn(
            LevelChoice(
                ActorId.PLAYER, emptyList(), Level.of(4), CharacterClass.Choice.GeneralFeat(GENERAL_FEATS),
                GENERAL_FEATS.map(Pick::GeneralFeat),
            ),
        )
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndSaves.read(dndSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase naming a feat the rules don't hold is refused as damaged`() {
        // Given
        val text = theSaveWith(GRAPPLERS_INCREASE, "\"feat\":\"srd52:feat/grappler\"", "\"feat\":\"srd52:feat/wrestler\"")
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.decision.resume.choice.feat"))

        // When
        val actual = dndJsonSaves.read(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase of an ability the feat doesn't raise is refused as damaged`() {
        // Given
        val text = theSaveWith(GRAPPLERS_INCREASE, "\"ability\":\"Dexterity\"", "\"ability\":\"Wisdom\"")
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.decision.resume"))

        // When
        val actual = dndJsonSaves.read(text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level taken with ability score improvement reads back with its scores and feat, the hero's and a companion's`() {
        // Given
        val advanced = listOf(ActorId.PLAYER, A_COMPANION).map { DndEvent.CharacterAdvanced(it, A_LEVEL_IMPROVING_STRENGTH, 6) }
        val expected = List(2) { 12 to listOf(ABILITY_SCORE_IMPROVEMENT.id) }

        // When
        val read = dndSaves.read(dndSaves.write(aSaveHolding(events = advanced))) as SaveFormat.Read.Saved
        val actual = read.save.advanced().map { entry ->
            val build = buildOf(levels = levels(AN_IMPROVING_FIGHTER, 3) + entry).built()
            build.abilities[Ability.Strength].value to entry.answers.flatMap { it.summary.feats }.map { it.id }
        }

        // Then
        assertEquals(expected, actual)
    }
}
