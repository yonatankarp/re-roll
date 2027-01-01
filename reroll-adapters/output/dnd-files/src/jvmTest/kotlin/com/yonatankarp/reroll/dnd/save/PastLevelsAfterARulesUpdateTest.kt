package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.EVERY_SRD_SPECIES
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.system.aRulebookWithCompanions
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.save.run.StoredSaves
import kotlin.test.Test
import kotlin.test.assertEquals

// A save keeps the levels its heroes took with the answers the rules asked then. Rules updates add choices to levels,
// so a level taken before one was added lacks its answer: the save still loads under the rules as they are now and
// plays on. The hero took the improving Fighter's fourth level as it was, a feat, its increases and a mastery; the
// update asks a skill first there, and a mastery at the fifth.

/** The improving Fighter as an update has it: its fourth level asks a skill before the feat, its fifth a mastery. */
private val THE_UPDATED_FIGHTER: CharacterClass = characterClass(
    AN_IMPROVING_FIGHTER.id.content.toString(), CharacterClass.HitDie.D10,
    choices = mapOf(
        Level.of(4) to listOf(
            CharacterClass.Choice.Skills(1, listOf(Skill.Athletics, Skill.Perception)),
            CharacterClass.Choice.GeneralFeat(GENERAL_FEATS),
            CharacterClass.Choice.WeaponMastery(1),
        ),
        Level.of(5) to listOf(CharacterClass.Choice.WeaponMastery(1)),
    ),
    primaryAbilities = listOf(Ability.Strength),
)

/** The rules after the update. */
private val THE_UPDATED_RULES: Rulebook = aRulebookWithCompanions(
    classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD, THE_UPDATED_FIGHTER),
    species = EVERY_SRD_SPECIES,
)

/** The hero at its third level of the improving Fighter. */
private val A_THIRD_LEVEL_FIGHTER: CharacterBuild = buildOf(abilityScores(strength = 19), levels = levels(AN_IMPROVING_FIGHTER, 3)).built()

// Its fourth level, taken before the update with no skill.
private val THE_FOURTH_LEVEL_TAKEN = DndEvent.CharacterAdvanced(
    ActorId.PLAYER,
    CharacterBuild.LevelEntry(
        AN_IMPROVING_FIGHTER,
        listOf(feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Constitution to 1), increase(Ability.Wisdom to 1), weaponMastery("dagger")),
    ),
    36,
)

// The run a save kept before the update, taken up under the rules after it: its start and its events folded.
private fun takenUpAfterTheUpdate(): DndState {
    val kept = dndSaves.write(aSaveHolding(state = aRunOfTheHero(A_THIRD_LEVEL_FIGHTER), events = listOf(THE_FOURTH_LEVEL_TAKEN)))
    val happened = (StoredSaves(DndRecords(THE_UPDATED_RULES)).read(kept) as SaveFormat.Read.Saved).save.log.single().events
    val started = ((happened.first() as Happened.OfRun).event as RunEvent.RunStarted).state.system
    val rules = DndSystem(THE_UPDATED_RULES)
    return happened.mapNotNull { ((it as? Happened.OfSystem)?.occurrence as? Occurrence.Own)?.event }.fold(started, rules::applyEvent)
}

class PastLevelsAfterARulesUpdateTest {
    @Test
    fun `a save whose past level lacks the choice an update added still loads and takes its next level's answer`() {
        // Given
        val rules = DndSystem(THE_UPDATED_RULES)
        val run = takenUpAfterTheUpdate()
        val expected = listOf(CharacterBuild.LevelEntry(THE_UPDATED_FIGHTER, listOf(CharacterBuild.Answer.WeaponMastery(setOf(SrdItems.mace)))))

        // When
        val mastery = rules.levelAsked(DndFrame.BuildStep(ActorId.PLAYER, emptyList()), run)
        val actual = mastery?.let { rules.runFrame(it.answered(Option.Id(SrdItems.mace.toString())), run, noDice()).events }.orEmpty()
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.CharacterAdvanced)?.entry }

        // Then
        assertEquals(expected, actual)
    }
}
