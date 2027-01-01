package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.Sheet
import com.yonatankarp.reroll.dnd.system.heroName
import com.yonatankarp.reroll.dnd.system.recommendedSpecies
import com.yonatankarp.reroll.dnd.view.choice.AskedWords
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.short
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The ways into a run before a hero is chosen, the sheet's parts along the top, none entered yet: every option as a plain card, and three doors, a ready hero (the
 * pregens, each by its portrait where the content has one, and a hero of each class, each pictured by its class and,
 * where the content has a picture of a hero of its class and species, by that, as a pregen with no portrait), a question of how the player likes to play that
 * suggests one, each answer pictured, and building one;
 * where no hero can be built, only the pregens' cards.
 */
internal class WaysIn(private val rulebook: Rulebook, private val names: Names, private val words: ContentWords) {
    fun of(choice: ChooseCharacter, state: DndState): Creation {
        val pregens = choice.offered.mapNotNull { (way, option) ->
            (way as? ChooseCharacter.Way.OfPregen)?.let { pregen(option.id, it.pregen) }
        }
        val ready = choice.offered.mapNotNull { (way, option) ->
            (way as? ChooseCharacter.Way.Ready)?.let { it.characterClass to ready(option.id, it.characterClass) }
        }
        val build = choice.offered.firstOrNull { it.what == ChooseCharacter.Way.Build }?.option?.id
            ?: return creation("", pregens, emptyList())
        val worded = AskedWords(rulebook, names, state).of(choice)
        val plain = choice.options.map { card(it.id, worded.getValue(it.id), null, null) }
        val answers = STYLES.mapNotNull { style ->
            val fitting = style.classes.mapNotNull { wanted -> ready.find { it.first.id.content.name == wanted }?.second }
            fitting.takeIf { it.isNotEmpty() }?.let { heroes ->
                Creation.Question.Answer(
                    style.label, style.summary, heroes.mapIndexed { index, hero -> hero.copy(recommended = index == 0) }, style.icon,
                )
            }
        }
        val doors = listOfNotNull(
            Creation.Door("Pick a ready hero", "One click, and you're playing.", null, pregens + ready.map { it.second }, null, Icon.Figures),
            answers.takeIf { it.isNotEmpty() }?.let {
                Creation.Door(
                    "Answer a question", "Say how you like to play; we suggest a hero.", null, emptyList(),
                    Creation.Question("How do you like to play?", it), Icon.Quill,
                )
            },
            Creation.Door("Build it myself", "Every choice is yours, and each starts on a good one.", build, emptyList(), null, Icon.Anvil),
        )
        return creation("Who will you play?", plain, doors)
    }

    /** A pregen by its name and portrait, its hero, level and background, then its scores and the gear it carries. */
    private fun pregen(option: Option.Id, pregen: Pregen): Creation.Choice {
        val build = pregen.build
        val summary = listOf(pregen.hero ?: pregen.name, "Level ${build.levels.size}", names.nameOf(build.background.id))
        val scores = Ability.entries.joinToString(" · ") { "${it.short} ${build.base[it].value}" }
        val gear = "Gear: ${pregen.equipment.joinToString(", ") { names.nameOf(it) }}"
        val picture = build.levels.firstOrNull()?.let { classPicture(it.characterClass.id.content.name) }
        val portrait = words.portrait(pregen.id.content)
            ?: build.levels.firstOrNull()?.let { words.classPicture(it.characterClass.id.content, build.species.id) }
        return card(option, pregen.name, summary.joinToString(" · "), "$scores\n\n$gear", picture, portrait?.path)
    }

    /**
     * A ready hero of [characterClass], by the name its class suggests, else by its species and class, of the species
     * suggested for it, with a line on how the class plays, pictured as the content shows a hero of that class and species.
     */
    private fun ready(option: Option.Id, characterClass: CharacterClass): Creation.Choice {
        val suggested = rulebook.recommendedSpecies(characterClass).id
        val species = names.nameOf(suggested)
        val className = names.nameOf(characterClass.id.content)
        val label = characterClass.heroName ?: "$species $className"
        return card(
            option, label, "$species $className. ${pitchOf(characterClass)}", null, classPicture(characterClass.id.content.name),
            words.classPicture(characterClass.id.content, suggested)?.path,
        )
    }

    private fun card(option: Option.Id, label: String, summary: String?, detail: String?, icon: Icon? = null, portrait: PicturePath? = null) =
        Creation.Choice(option, label, summary, detail, selected = false, recommended = false, icon = icon, picture = portrait)

    // Where a hero can be built, the sheet's parts stand along the top before any is entered: none current, none to go to.
    private fun creation(heading: String, choices: List<Creation.Choice>, doors: List<Creation.Door>) = Creation(
        steps = if (doors.isEmpty()) emptyList() else Sheet.Section.entries.map { Creation.Step(it.title, Creation.Step.Status.Todo, null) }, heading = heading, intro = null, choices = choices, summary = emptyList(), doors = doors,
        groups = emptyList(), steppers = null, hero = null, review = emptyList(), next = null,
    )

    /** How a player may like to play, its picture, and the classes, by name, that suit it, best first. */
    private class Style(val label: String, val summary: String, val icon: Icon, val classes: List<String>)

    private companion object {
        val STYLES = listOf(
            Style("Up close", "In the thick of the fight.", Icon.SwordAndShield, listOf("fighter", "barbarian", "paladin")),
            Style("From afar", "Out of reach, with bow or blast.", Icon.Bullseye, listOf("ranger", "warlock", "fighter")),
            Style("With magic", "Spells that change the battle.", Icon.Wand, listOf("wizard", "sorcerer", "warlock")),
            Style("Sneaky", "Unseen, unheard, and right behind them.", Icon.Mask, listOf("rogue", "monk", "ranger")),
            Style("Helping friends", "Healing, guarding and cheering the party on.", Icon.HeartInHand, listOf("cleric", "bard", "druid", "paladin")),
        )
    }
}
