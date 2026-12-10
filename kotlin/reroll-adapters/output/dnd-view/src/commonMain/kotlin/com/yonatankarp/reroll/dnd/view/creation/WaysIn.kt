package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.recommendedSpecies
import com.yonatankarp.reroll.dnd.view.choice.AskedWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.short
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The ways into a run before a hero is chosen: every option as a plain card, and three doors, a ready hero (the
 * pregens and a hero of each class), a question of how the player likes to play that suggests one, and building one;
 * where no hero can be built, only the pregens' cards.
 */
internal class WaysIn(private val rulebook: Rulebook, private val names: Names) {
    fun of(choice: ChooseCharacter, state: DndState): Creation {
        val pregens = choice.pregens.zip(choice.options) { pregen, option -> pregen(option.id, pregen) }
        if (choice.classes.isEmpty()) return creation("", pregens, emptyList())
        val worded = AskedWords(names, state).of(choice)
        val plain = choice.options.map { card(it.id, worded.getValue(it.id), null, null) }
        val ready = choice.classes.zip(choice.options.drop(choice.pregens.size)) { characterClass, option ->
            characterClass to ready(option.id, characterClass)
        }
        val answers = STYLES.mapNotNull { style ->
            val fitting = style.classes.mapNotNull { wanted -> ready.find { it.first.id.content.name == wanted }?.second }
            fitting.takeIf { it.isNotEmpty() }?.let { heroes ->
                Creation.Question.Answer(
                    style.label, style.summary, heroes.mapIndexed { index, hero -> hero.copy(recommended = index == 0) },
                )
            }
        }
        val build = choice.options.last().id
        val doors = listOfNotNull(
            Creation.Door("Pick a ready hero", "One click, and you're playing.", null, pregens + ready.map { it.second }, null),
            answers.takeIf { it.isNotEmpty() }?.let {
                Creation.Door(
                    "Answer a question", "Say how you like to play; we suggest a hero.", null, emptyList(),
                    Creation.Question("How do you like to play?", it),
                )
            },
            Creation.Door("Build it myself", "Every choice is yours, and each starts on a good one.", build, emptyList(), null),
        )
        return creation("Who will you play?", plain, doors)
    }

    /** A pregen by its name, its hero, level and background, then its scores and the gear it carries. */
    private fun pregen(option: Option.Id, pregen: Pregen): Creation.Choice {
        val build = pregen.build
        val summary = listOfNotNull(names.heroOf(pregen.id), "Level ${build.levels.size}", names.nameOf(build.background.id))
        val scores = Ability.entries.joinToString(" · ") { "${it.short} ${build.base[it].value}" }
        val gear = "Gear: ${pregen.equipment.joinToString(", ") { names.nameOf(it) }}"
        return card(option, pregen.name, summary.joinToString(" · "), "$scores\n\n$gear")
    }

    /** A ready hero of [characterClass], of the species suggested for it, with a line on how the class plays. */
    private fun ready(option: Option.Id, characterClass: CharacterClass): Creation.Choice {
        val species = names.nameOf(rulebook.recommendedSpecies(characterClass).id)
        val className = names.nameOf(characterClass.id.content)
        val pitch = PITCHES[characterClass.id.content.name] ?: "Relies on ${characterClass.primaryAbilities.joinToString(" or ") { it.words }}."
        return card(option, "$species $className", "$species $className. $pitch", null)
    }

    private fun card(option: Option.Id, label: String, summary: String?, detail: String?) =
        Creation.Choice(option, label, summary, detail, selected = false, recommended = false)

    private fun creation(heading: String, choices: List<Creation.Choice>, doors: List<Creation.Door>) = Creation(
        steps = emptyList(), heading = heading, intro = null, choices = choices, summary = emptyList(), doors = doors,
        groups = emptyList(), steppers = null, hero = null, review = emptyList(), next = null,
    )

    /** How a player may like to play, and the classes, by name, that suit it, best first. */
    private class Style(val label: String, val summary: String, val classes: List<String>)

    private companion object {
        /** One line on how each class plays, for newcomers. */
        val PITCHES = mapOf(
            "barbarian" to "Shrugs off blows and hits back twice as hard.",
            "bard" to "Cheers friends on, talks foes down, and knows a spell for it.",
            "cleric" to "Heals the party and smites whatever threatens it.",
            "druid" to "Calls on nature's magic, and heals in a pinch.",
            "fighter" to "Tough, armored, and good with every weapon.",
            "monk" to "Quick fists and quicker feet.",
            "paladin" to "A holy knight who guards friends and smites foes.",
            "ranger" to "Strikes from afar and never loses a trail.",
            "rogue" to "Sneaks, picks locks, and strikes where it hurts.",
            "sorcerer" to "Born with magic, and blasts foes with it.",
            "warlock" to "Bargained for power, and hurls it from afar.",
            "wizard" to "Studied a spell for every problem.",
        )

        val STYLES = listOf(
            Style("Up close", "In the thick of the fight.", listOf("fighter", "barbarian", "paladin")),
            Style("From afar", "Out of reach, with bow or blast.", listOf("ranger", "warlock", "fighter")),
            Style("With magic", "Spells that change the battle.", listOf("wizard", "sorcerer", "warlock")),
            Style("Sneaky", "Unseen, unheard, and right behind them.", listOf("rogue", "monk", "ranger")),
            Style("Helping friends", "Healing, guarding and cheering the party on.", listOf("cleric", "bard", "druid", "paladin")),
        )
    }
}
