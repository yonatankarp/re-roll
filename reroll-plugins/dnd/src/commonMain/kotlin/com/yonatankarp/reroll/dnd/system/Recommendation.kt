package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.feature.OriginChoice

// What a new hero starts as before the player changes anything: what a newcomer gets the most from. Always the same
// for the same options, so the sheet shows the hero the player will get.

/** The class a hero built from nothing starts as, while the content has it. */
private const val FIRST_CLASS = "fighter"

/** How many abilities a background's increase raises at most. */
private const val RAISED = 3

/** The species a new hero of each class starts as, by name, to match the class's own pictures. Any species is as strong. */
private val SPECIES_FOR = mapOf(
    "barbarian" to "goliath",
    "bard" to "tiefling",
    "cleric" to "elf",
    "druid" to "orc",
    "fighter" to "dwarf",
    "monk" to "dragonborn",
    "paladin" to "human",
    "ranger" to "human",
    "rogue" to "elf",
    "sorcerer" to "elf",
    "warlock" to "tiefling",
    "wizard" to "human",
)

/** The name a new hero of each class goes by until the player gives it one, by the class's name. */
private val HERO_NAMES = mapOf(
    "barbarian" to "Grenna Stormhide",
    "bard" to "Velis Ashsong",
    "cleric" to "Aelar Dawnward",
    "druid" to "Mogra Thornroot",
    "fighter" to "Bruni Ironhold",
    "monk" to "Kesh Emberpalm",
    "paladin" to "Tamsin Hale",
    "ranger" to "Wren Ashby",
    "rogue" to "Sylas Quickstep",
    "sorcerer" to "Nym Starfire",
    "warlock" to "Kallista Vex",
    "wizard" to "Edric Quill",
)

/** Spells a newcomer gets the most from, by name, best first. Any other follows in the order offered. */
private val SPELL_ORDER = listOf(
    "fire-bolt",
    "eldritch-blast",
    "sacred-flame",
    "toll-the-dead",
    "vicious-mockery",
    "produce-flame",
    "starry-wisp",
    "sorcerous-burst",
    "ray-of-frost",
    "shillelagh",
    "guidance",
    "mind-sliver",
    "shocking-grasp",
    "light",
    "mage-hand",
    "minor-illusion",
    "magic-missile",
    "cure-wounds",
    "healing-word",
    "guiding-bolt",
    "bless",
    "shield",
    "sleep",
    "hex",
    "hunters-mark",
    "thunderwave",
    "burning-hands",
    "chromatic-orb",
    "faerie-fire",
    "entangle",
    "shield-of-faith",
    "mage-armor",
    "dissonant-whispers",
    "detect-magic",
)

/** Feats a newcomer gets the most from, by name, best first. Any other follows in the order offered. */
private val FEAT_ORDER = listOf(
    "defense",
    "alert",
    "tough",
    "lucky",
    "skilled",
    "healer",
    "savage-attacker",
    "magic-initiate",
)

/** Skills a newcomer uses most, best first, after what the class needs most. */
private val SKILL_ORDER = listOf(
    Skill.Perception,
    Skill.Stealth,
    Skill.Athletics,
    Skill.Insight,
    Skill.Persuasion,
    Skill.Arcana,
    Skill.Investigation,
    Skill.Survival,
    Skill.Acrobatics,
    Skill.Medicine,
    Skill.Deception,
    Skill.Intimidation,
    Skill.Religion,
    Skill.Nature,
    Skill.History,
    Skill.SleightOfHand,
    Skill.AnimalHandling,
    Skill.Performance,
)

/** The class a hero built from nothing starts as: the fighter, else the first in the content. */
fun Rulebook.firstClass(): CharacterClass =
    classes.firstOrNull { it.id.name == FIRST_CLASS } ?: classes.first()

/** The species a hero of [characterClass] starts as: the one for its class, else the first in the content. */
fun Rulebook.recommendedSpecies(characterClass: CharacterClass): Species =
    species.firstOrNull { it.id.name == SPECIES_FOR[characterClass.id.name] } ?: species.first()

/** The name a new hero of this class goes by until the player gives it one; null for a class that suggests none. */
val CharacterClass.heroName: String? get() = HERO_NAMES[id.name]

/** The standard array, highest first, placed by what [characterClass] needs most. */
internal fun recommendedScores(characterClass: CharacterClass): AbilityScores {
    val placed = characterClass.priority.zip(ScoreMethod.STANDARD_ARRAY).toMap()
    fun score(ability: Ability) = Ability.Score.of(placed.getValue(ability))
    return AbilityScores(
        strength = score(Ability.Strength),
        dexterity = score(Ability.Dexterity),
        constitution = score(Ability.Constitution),
        intelligence = score(Ability.Intelligence),
        wisdom = score(Ability.Wisdom),
        charisma = score(Ability.Charisma),
    )
}

/** [background]'s increase: +2 to the one of its abilities [characterClass] needs most, and +1 to the next. */
fun recommendedIncrease(characterClass: CharacterClass, background: Background): Map<Ability, Int> {
    val (best, next) = characterClass.priority.filter { it in background.abilities }
    return mapOf(best to 2, next to 1)
}

/**
 * The background that raises what [characterClass] needs most, the abilities weighed by the square of how high they
 * stand in its priority, and for a class that casts spells one whose own feat teaches more, by 20. Only a background
 * that gives a feat, or asks for one, is recommended; the first of equals; null when none does.
 */
fun Rulebook.recommendedBackground(characterClass: CharacterClass): Background? {
    val priority = characterClass.priority
    fun worth(background: Background): Int {
        val spells = if (characterClass.spellcastingAbility != null && background.feat?.teachesSpells == true) 20 else 0
        // A background whose increase goes to any ability is weighed by the three it would raise, as one of three is.
        val raised = priority.filter { it in background.abilities }.take(RAISED)
        return spells + raised.sumOf { (Ability.entries.size - priority.indexOf(it)).let { it * it } }
    }
    return backgrounds.filter { it.givesAFeat }.maxByOrNull(::worth)
}

/**
 * The pick a new hero starts on for what [ahead] offers, the first of equals: a weapon the class would start with
 * first, in the order it would take them; a spell that plays in a fight before one only told of, then the one a newcomer
 * gets the most from; a feat a newcomer gets the most from; a skill of an ability the
 * class needs more, then one a newcomer uses more; an invocation whose content plays more than it tells; a level's feat and its increase as a companion takes them; anything else,
 * the first offered.
 */
internal fun Rulebook.recommended(ahead: PickAhead, characterClass: CharacterClass): Pick {
    when (ahead.choice) {
        is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease -> return chosenOutright(ahead, characterClass)
        CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
        is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
        is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Variant, is CharacterClass.Choice.Invocations,
        is CharacterClass.Choice.SpellsFrom,
        -> Unit
    }
    val gear by lazy { startingGear(characterClass, ahead.character.abilities) }
    fun skill(skill: Skill) = characterClass.skillRank(skill)
    fun rank(pick: Pick): Int = when (pick) {
        is Pick.Mastery -> gear.indexOf(pick.weapon).takeIf { it >= 0 } ?: gear.size
        is Pick.LearnedSpell -> (if (pick.spell.acts) 0 else SPELL_ORDER.size + 1) + SPELL_ORDER.rankOf(pick.spell.id.name)
        is Pick.FightingStyle -> FEAT_ORDER.rankOf(pick.feat.id.name)
        is Pick.Proficiency -> skill(pick.skill)
        is Pick.Expertise -> skill(pick.skill)
        is Pick.Invocation -> if (pick.invocation.tells) 1 else 0
        is Pick.Subclass, is Pick.Variant, is Pick.GeneralFeat, is Pick.Increase -> 0
    }
    return ahead.picks.minBy(::rank)
}

/**
 * The origin pick a new hero starts on for what [ahead] offers, the first of equals: a skill as for the class's picks,
 * a feat a newcomer gets the most from, and for its species' spells its highest of the abilities on offer, the first
 * listed of equals; anything else, the first offered.
 */
internal fun recommendedOrigin(ahead: Walked.Ahead<OriginChoice, OriginPick>, characterClass: CharacterClass): OriginPick {
    val best = when (val choice = ahead.choice) {
        is OriginChoice.SpellAbility -> OriginPick.SpellAbility(choice.from.maxBy { ahead.character.abilities[it].value })
        is OriginChoice.Skills, is OriginChoice.Lineage, is OriginChoice.Feat -> null
    }
    fun rank(pick: OriginPick): Int = when (pick) {
        is OriginPick.Proficiency -> characterClass.skillRank(pick.skill)
        is OriginPick.OriginFeat -> FEAT_ORDER.rankOf(pick.feat.id.name)
        is OriginPick.SpellAbility -> if (pick == best) 0 else 1
        is OriginPick.Lineage -> 0
    }
    return ahead.picks.minBy(::rank)
}

/** A skill of an ability the class needs more first, then one a newcomer uses more. */
private fun CharacterClass.skillRank(skill: Skill): Int =
    priority.indexOf(skill.ability) * SKILL_ORDER.size + SKILL_ORDER.indexOf(skill)

/** Where [name] stands in the list, every name not in it after every one that is. */
private fun List<String>.rankOf(name: String): Int = indexOf(name).takeIf { it >= 0 } ?: size
