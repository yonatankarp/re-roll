package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence

// Making a hero on the sheet with the content companions are made from: the four classes the rules play, the halfling
// and the orc, or every species, and the SRD's four backgrounds.

/**
 * Content that makes heroes from [classes], [species] and [backgrounds], by default the four classes, the halfling and
 * the orc, and the SRD's four backgrounds, beside [pregens], by default none; or the findings that refuse it.
 */
fun heroContent(
    classes: List<CharacterClass> = listOf(CLERIC, FIGHTER, ROGUE, WIZARD),
    species: List<Species> = listOf(HALFLING, ORC),
    backgrounds: List<Background> = listOf(ACOLYTE, CRIMINAL, SAGE, SOLDIER),
    pregens: List<Pregen> = emptyList(),
): Rulebook.Result = Rulebook.of(
    pregens, EVERY_SRD_ARMOUR, EVERY_SRD_WEAPON, SRD_SHIELDS, SRD_MONSTERS, SRD_PRICES, classes, species, backgrounds,
)

/** The rulebook [heroContent] makes. */
fun aRulebookMakingHeroes(
    classes: List<CharacterClass> = listOf(CLERIC, FIGHTER, ROGUE, WIZARD),
    species: List<Species> = listOf(HALFLING, ORC),
    backgrounds: List<Background> = listOf(ACOLYTE, CRIMINAL, SAGE, SOLDIER),
    pregens: List<Pregen> = emptyList(),
): Rulebook = when (val result = heroContent(classes, species, backgrounds, pregens)) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** What the player answers to make a ready hero of [characterClass]. */
fun readyHero(characterClass: CharacterClass) = "ready:${characterClass.id}"

/** What the player answers to build a hero from nothing. */
const val BUILD_YOURSELF = "build"

/**
 * A hero as the sheet holds it, as a test compares it: its class, species and background, its scores before the
 * increase, the increase, and its class's and its origin's picks by the choice each answers, each named as its option
 * is.
 */
data class Hero(
    val characterClass: CharacterClass,
    val species: Species,
    val background: Background,
    val method: ScoreMethod,
    val base: AbilityScores,
    val increase: Map<Ability, Int>,
    val picks: Map<String, List<String>>,
    val originPicks: Map<String, List<String>> = emptyMap(),
)

val Sheet.hero: Hero
    get() = Hero(
        characterClass,
        species,
        background,
        method,
        base,
        increase,
        picks.mapValues { (_, taken) -> taken.map { it.option.id.value } },
        originPicks.mapValues { (_, taken) -> taken.map { it.option.id.value } },
    )

/** Scores written "str/dex/con/int/wis/cha": "15/14/13/8/12/10". */
fun scoresOf(text: String): AbilityScores {
    val (strength, dexterity, constitution, intelligence, wisdom, charisma) = text.split("/").map(String::toInt)
    return abilityScores(strength, dexterity, constitution, intelligence, wisdom, charisma)
}

private operator fun <T> List<T>.component6(): T = this[5]

/**
 * The decision waiting once the player, choosing a character in a new run of [rules], by default those with the
 * halfling and the orc, has given [answers] in order.
 */
fun theSheetDecisionAfter(
    vararg answers: String,
    rules: DndSystem = THE_RULES_WITH_COMPANIONS,
): Decision<DndFrame, DndResume> {
    val run = aNewRun(rules)
    var decision = requireNotNull(rules.nextDecision(run)) { "No choice of character" }
    for (answer in answers) {
        val result = rules.runFrame(decision.answered(Option.Id(answer)), run, noDice())
        decision = result.next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision
    }
    return decision
}

/** The sheet the player is making their hero on once they have given [answers] in order. */
fun theSheetAfter(vararg answers: String, rules: DndSystem = THE_RULES_WITH_COMPANIONS): Sheet =
    when (val asked = theSheetDecisionAfter(*answers, rules = rules).resume) {
        is MakeHero -> asked.sheet
        is ChooseCharacter, is TurnOf, is MoveTo, is MissedAttack, is InitiativeSwap, is PickTargets, is AimArea, is ChooseCommand, is ChooseCondition, is ChooseForm, is GearChoice,
        is ShopChoice, is ShortRestChoice, is LevelChoice, is ChooseHindrance, is ChooseGuidedSkill, is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer,
        is LuckOffer, is HitOffer, is CastOn, is PrepareChoice, is HitPointsChoice,
        -> error("No sheet is asked but $asked")
    }

/** The ids of the options the sheet offers once the player has given [answers]. */
fun theSheetOptionsAfter(vararg answers: String, rules: DndSystem = THE_RULES_WITH_COMPANIONS): List<String> =
    theSheetDecisionAfter(*answers, rules = rules).options.map { it.id.value }

/** The character the player begins the adventure as, having given [answers] and then accepted the sheet. */
fun theHeroMadeBy(vararg answers: String, rules: DndSystem = THE_RULES_WITH_COMPANIONS): DndEvent.CharacterChosen {
    val decision = theSheetDecisionAfter(*answers, rules = rules)
    val result = rules.runFrame(decision.answered(Option.Id("accept")), aNewRun(rules), noDice())
    return result.events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
        .filterIsInstance<DndEvent.CharacterChosen>().single()
}
