package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The one sheet a new hero is made on, always complete: the [characterClass], [species] and [background], the [base]
 * scores set by [method] before the background's [increase], the [picks] the class's first level asks and then the
 * [originPicks] its species and origin feats ask, by the key of the choice each answers, in the order asked, and the
 * [name] the player typed, if they did. [at] is the part the player is looking at. Built only by completing a draft,
 * so every part is one the rules allow.
 */
class Sheet internal constructor(
    val at: Section,
    val method: ScoreMethod,
    val characterClass: CharacterClass,
    val species: Species,
    val background: Background,
    val base: AbilityScores,
    increase: Map<Ability, Int>,
    picks: Map<String, List<Pick>>,
    originPicks: Map<String, List<OriginPick>>,
    offers: Map<String, List<Pick>>,
    originOffers: Map<String, List<OriginPick>>,
    originOwners: Map<String, ContentId>,
    answers: List<CharacterBuild.Answer>,
    /** The name the player gave the hero; null while they have typed none. */
    val name: String? = null,
) {
    val increase: Map<Ability, Int> = increase.toMap()

    val picks: Map<String, List<Pick>> = picks.mapValues { (_, taken) -> taken.toList() }

    val originPicks: Map<String, List<OriginPick>> = originPicks.mapValues { (_, taken) -> taken.toList() }

    /** What each choice offered at its first pick, by its key: what each of its picks could be instead. */
    val offers: Map<String, List<Pick>> = offers.mapValues { (_, offered) -> offered.toList() }

    /** What each origin choice offered at its first pick, by its key. */
    val originOffers: Map<String, List<OriginPick>> = originOffers.mapValues { (_, offered) -> offered.toList() }

    /** Who asks each origin choice, by its key: the species, or the origin feat whose choice it is. */
    val originOwners: Map<String, ContentId> = originOwners.toMap()

    /** The picks as the build takes them, one answer each, in the order asked. */
    internal val answers: List<CharacterBuild.Answer> = answers.toList()

    /** The parts of the sheet, in the order Next walks them: the species first, the review last. */
    enum class Section(val label: String) {
        Species("species"),
        Class("class"),
        Background("background"),
        Abilities("abilities"),
        Skills("skills"),
        Name("name"),
        Review("review"),
        ;

        /** The part after this one; none after the review. */
        val next: Section? get() = entries.getOrNull(ordinal + 1)
    }

    /** The sheet as a draft that asks for every part it holds. */
    internal fun draft(): Draft = Draft(characterClass, species, background, base, increase, picks, originPicks, name)

    internal fun lookingAt(section: Section): Sheet = Sheet(
        at = section,
        method = method,
        characterClass = characterClass,
        species = species,
        background = background,
        base = base,
        increase = increase,
        picks = picks,
        originPicks = originPicks,
        offers = offers,
        originOffers = originOffers,
        originOwners = originOwners,
        answers = answers,
        name = name,
    )

    /** What the offers and answers follow from is compared; they are the same whenever the rest is. */
    override fun equals(other: Any?): Boolean = other is Sheet && other.at == at && other.method == method &&
        other.characterClass == characterClass && other.species == species && other.background == background &&
        other.base == base && other.increase == increase && other.picks == picks && other.originPicks == originPicks &&
        other.name == name

    override fun hashCode(): Int =
        listOf(at, method, characterClass, species, background, base, increase, picks, originPicks, name).hashCode()

    override fun toString(): String =
        "Sheet(at=$at, method=$method, class=${characterClass.id}, species=${species.id}, background=${background.id}, " +
            "base=$base, increase=$increase, picks=$picks, originPicks=$originPicks, name=$name)"
}
