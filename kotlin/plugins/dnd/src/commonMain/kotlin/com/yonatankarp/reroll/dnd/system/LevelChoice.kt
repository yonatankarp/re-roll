package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * What [actor] picks for [choice] as it goes up to [level] of its class, having [answered] the level's choices before
 * it: one of [picks], each offered under its own id.
 */
class LevelChoice(
    val actor: ActorId,
    answered: List<CharacterBuild.Answer>,
    val level: Level,
    val choice: CharacterClass.Choice,
    picks: List<Pick>,
) : DndResume {
    val answered: List<CharacterBuild.Answer> = answered.toList()

    val picks: List<Pick> = picks.toList()

    init {
        require(this.picks.isNotEmpty()) { "A level's choice offers something" }
    }

    /** The options, one for each pick, in the order offered. */
    val options: List<Option> get() = picks.map { it.option }

    /** Where the decision asking it is told apart from others: the actor, the level and the choice. */
    val key: String get() = "dnd5.5e:build:${actor.value}:${level.value}:${choice.key}-0"

    val prompt: String
        get() = when (choice) {
            CharacterClass.Choice.Subclass -> "Choose a subclass."
            CharacterClass.Choice.Spells -> "Choose a spell."
            is CharacterClass.Choice.Expertise -> "Choose a skill."
        }

    override fun answered(answer: Option.Id): DndFrame {
        val pick = requireNotNull(picks.find { it.option.id == answer }) { "Not a pick on offer: $answer" }
        return DndFrame.BuildStep(actor, answered + pick.answer)
    }

    override fun equals(other: Any?): Boolean = other is LevelChoice && other.actor == actor &&
        other.answered == answered && other.level == level && other.choice == choice && other.picks == picks

    override fun hashCode(): Int = listOf(actor, answered, level, choice, picks).hashCode()

    override fun toString(): String =
        "LevelChoice(actor=$actor, answered=$answered, level=${level.value}, choice=$choice, picks=$picks)"
}

private val CharacterClass.Choice.key: String
    get() = when (this) {
        CharacterClass.Choice.Subclass -> "subclass"
        CharacterClass.Choice.Spells -> "spells"
        is CharacterClass.Choice.Expertise -> "expertise"
    }

/** A subclass by its id and name, a spell by its id and level, a skill by its name. */
private val Pick.option: Option
    get() = when (this) {
        is Pick.Subclass -> Option(Option.Id(subclass.id.toString()), subclass.name)
        is Pick.LearnedSpell -> Option(Option.Id(spell.id.toString()), "${spell.id} (level ${spell.level.value})")
        is Pick.Expertise -> Option(Option.Id(skill.name.replaceFirstChar { it.lowercase() }), skill.name)
    }
