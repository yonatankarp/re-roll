package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseForm
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A step of making or levelling up a character, drawn in place of its decision's options: the ways in before a hero is
 * chosen, the hero sheet as each of its parts, and a level's pick as its cards; none for any other decision.
 */
internal class Creations(rulebook: Rulebook, private val names: Names, words: ContentWords) {
    private val cards = PickCards(names, words)
    private val waysIn = WaysIn(rulebook, names, words)
    private val heroSheets = HeroSheets(rulebook, names, words)

    fun of(pending: Pending<DndFrame, DndResume>, state: DndState): Creation? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> when (val resume = pending.decision.resume) {
            is LevelChoice -> levelUp(resume, state)
            is HitPointsChoice -> hitPoints(resume, pending.decision.prompt, pending.decision.options, state)
            is PrepareChoice -> preparing(resume, pending.decision.options, state)
            is ChooseCharacter -> waysIn.of(resume, state)
            is MakeHero -> heroSheets.of(resume, state)
            is GearChoice, is ShopChoice, is TurnOf, is MissedAttack, is InitiativeSwap, is CastOn, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill, is MoveTo, is PickTargets,
            is ShortRestChoice, is AimArea, is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is LuckOffer, is HitOffer,
            -> null
        }
    }

    /**
     * A spell of the book to prepare, as a level's spell picks are drawn: a card for each spell offered, in the order
     * offered, under the name of the spell it goes in place of; none for whether to change the prepared spells, which is
     * asked as a choice.
     */
    private fun preparing(choice: PrepareChoice, options: List<Option>, state: DndState): Creation? = when (choice.mode) {
        PrepareChoice.Mode.Change -> null
        PrepareChoice.Mode.Fill, is PrepareChoice.Mode.Replace -> {
            val learned = state.actors[choice.actor]?.build?.learnedSpells.orEmpty().associateBy { it.id.toString() }
            Creation(
                steps = emptyList(),
                heading = SPELLBOOK,
                intro = (choice.mode as? PrepareChoice.Mode.Replace)?.let { "Prepare in place of ${names.nameOf(it.replacing.content)}." },
                choices = options.mapNotNull { option -> learned[option.id.value]?.let { cards.spell(option.id, it) } },
                summary = emptyList(),
                doors = emptyList(),
                groups = emptyList(),
                steppers = null,
                hero = null,
                review = emptyList(),
                next = null,
            )
        }
    }

    /**
     * A level's pick: the level reached, and a card for each pick offered, in the order offered, an increase with the
     * score it moves, the level's increases before it counted.
     */
    private fun levelUp(choice: LevelChoice, state: DndState): Creation = Creation(
        steps = emptyList(),
        heading = "Level ${choice.level.value}",
        intro = null,
        choices = choice.offered.map { (pick, option) ->
            (pick as? Pick.Increase)?.let { increase -> scoresGoingUp(choice, state)?.let { cards.increase(option.id, increase.ability, it[increase.ability].value) } }
                ?: cards.of(option.id, pick)
        },
        summary = emptyList(),
        doors = emptyList(),
        groups = emptyList(),
        steppers = null,
        hero = null,
        review = emptyList(),
        next = null,
    )

    // The character's scores with the level's picks so far, or none where it has no character to go up.
    private fun scoresGoingUp(choice: LevelChoice, state: DndState): AbilityScores? {
        val build = state.actors[choice.actor]?.build ?: return null
        val going = CharacterBuild.LevelEntry(build.levels.last().characterClass, choice.answered)
        return when (val result = CharacterBuild.of(build.base, build.species, build.background, build.backgroundIncrease, build.levels + going)) {
            is CharacterBuild.Result.Built -> result.build.abilities
            is CharacterBuild.Result.Refused -> null
        }
    }

    /**
     * How a level's Hit Points are taken, where the run asks each time: the level reached, what the system asks under it,
     * and a card for each way offered, under the system's own words for it, with the class's Hit Die named under the roll.
     */
    private fun hitPoints(choice: HitPointsChoice, prompt: String, options: List<Option>, state: DndState): Creation? {
        val build = state.actors[choice.actor]?.build ?: return null
        val characterClass = build.levels.last().characterClass
        val className = names.nameOf(characterClass.id.content)
        val summaries = mapOf(
            HitPointsChoice.AVERAGE to "$className · the same every time",
            HitPointsChoice.ROLL.id to "$className · d${characterClass.hitDie.die.sides} + Constitution",
        )
        return Creation(
            steps = emptyList(),
            heading = "Level ${build.classLevels.getValue(characterClass.id).value + 1}",
            intro = prompt,
            choices = options.map { Creation.Choice(it.id, it.label, summaries[it.id], null, selected = false, recommended = false) },
            summary = emptyList(),
            doors = emptyList(),
            groups = emptyList(),
            steppers = null,
            hero = null,
            review = emptyList(),
            next = null,
        )
    }
}

/** The heading of a choice of what to prepare from the spellbook. */
private const val SPELLBOOK = "Spellbook"
