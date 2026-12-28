package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.Sheet
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.system.firstClass
import com.yonatankarp.reroll.dnd.system.increases
import com.yonatankarp.reroll.dnd.system.recommendedBackground
import com.yonatankarp.reroll.dnd.system.recommendedIncrease
import com.yonatankarp.reroll.dnd.system.recommendedSpecies
import com.yonatankarp.reroll.dnd.view.sheet.signed
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.InPlay
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.short
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The choices of a hero's origin on the sheet: every species, class and background as a card, the one chosen marked
 * and the one suggested for the class recommended, a class's card pictured by its class's own picture where the content
 * has one; and how the scores are set, the background's raises and a stepper
 * for each score.
 */
internal class OriginGroups(private val rulebook: Rulebook, private val names: Names, private val words: ContentWords) {
    fun of(sheet: Sheet): List<Creation.Group> = when (sheet.at) {
        Sheet.Section.Species -> listOf(
            cards(
                "Choose your species", "Every species is as strong; pick the one you like.",
                rulebook.species.map { species(it, sheet, rulebook.recommendedSpecies(sheet.characterClass)) },
            ),
        )
        Sheet.Section.Class -> listOf(
            cards(
                "Choose your class", "Your class is how you fight and what you're best at.",
                rulebook.classes.map { characterClass(it, sheet, rulebook.firstClass()) },
            ),
        )
        Sheet.Section.Background -> listOf(
            cards(
                "Choose your background", "What you did before adventuring. It raises three abilities and gives a feat.",
                rulebook.backgrounds.map { background(it, sheet, rulebook.recommendedBackground(sheet.characterClass)) },
            ),
        )
        Sheet.Section.Abilities -> abilities(sheet)
        Sheet.Section.Skills, Sheet.Section.Name, Sheet.Section.Review -> emptyList()
    }

    /** A stepper for each score, its total with the background's raise and what it is key to, raising or lowering it as the method allows. */
    fun steppers(sheet: Sheet, offered: Set<Option.Id>): Creation.Steppers {
        val base = sheet.base
        fun change(ability: Ability, by: Int): Option.Id? {
            val scores = when (sheet.method) {
                ScoreMethod.Standard -> {
                    // A score steps to the next value of the array, swapping with the score that holds it.
                    val target = ScoreMethod.STANDARD_ARRAY.getOrNull(ScoreMethod.STANDARD_ARRAY.indexOf(base[ability].value) - by)
                    val other = Ability.entries.firstOrNull { base[it].value == target }
                    if (target == null || other == null) return null
                    base.with(mapOf(ability to target, other to base[ability].value))
                }
                ScoreMethod.PointBuy -> Ability.Score.parse(base[ability].value + by)?.let { base.with(mapOf(ability to it.value)) }
            } ?: return null
            return SheetChange.ChooseScores(scores).option.id.takeIf { it in offered }
        }
        val characterClass = sheet.characterClass
        val rows = Ability.entries.map { ability ->
            val raise = sheet.increase[ability] ?: 0
            val total = base[ability].value + raise
            val role = when {
                ability in characterClass.primaryAbilities -> "Key for a ${names.nameOf(characterClass.id.content)}"
                ability == characterClass.spellcastingAbility -> "Spellcasting"
                else -> ""
            }
            val raised = if (raise > 0) "${base[ability].value} +$raise background" else ""
            val note = listOf(raised, role).filter { it.isNotEmpty() }.joinToString(" · ")
            Creation.Steppers.Stepper(
                ability.words, "$total (${signed(Ability.Score.of(total).modifier)})", note, change(ability, -1), change(ability, 1),
            )
        }
        return when (sheet.method) {
            ScoreMethod.Standard -> Creation.Steppers("Standard array", "Raising one score swaps it with the next.", rows)
            ScoreMethod.PointBuy -> {
                val left = ScoreMethod.POINT_BUY_BUDGET - (ScoreMethod.pointsSpent(base) ?: 0)
                Creation.Steppers(
                    "Point buy", "$left of ${ScoreMethod.POINT_BUY_BUDGET} points left. Scores run from 8 to 15.", rows,
                )
            }
        }
    }

    private fun species(species: Species, sheet: Sheet, suggested: Species): Creation.Choice {
        val size = words.size(species.id)?.replaceFirstChar(Char::uppercaseChar)
        val detail = (listOfNotNull(words.text(species.id)) + species.traits.map(::featureLine)).joinToString("\n\n")
        return Creation.Choice(
            SheetChange.ChooseSpecies(species).option.id, names.nameOf(species.id), "$size · ${species.speed} ft speed",
            detail, selected = species == sheet.species, recommended = species == suggested, icon = speciesPicture(species.id.name),
        )
    }

    private fun characterClass(characterClass: CharacterClass, sheet: Sheet, suggested: CharacterClass): Creation.Choice {
        val armor = Armor.Type.entries.filter { it in characterClass.armorTraining.types }.map { it.name } +
            listOfNotNull("Shield".takeIf { characterClass.armorTraining.shields })
        val weapons = Weapon.Category.entries.filter { it in characterClass.weaponTraining.categories }.map { it.name }
        val saves = Ability.entries.filter { it in characterClass.savingThrows }.joinToString(", ") { it.short }
        val detail = listOf("Saving throws: $saves", "Armor: ${listed(armor)}", "Weapons: ${listed(weapons)}") +
            characterClass.grantsAt(Level.of(1)).map(::featureLine)
        return Creation.Choice(
            SheetChange.ChooseClass(characterClass).option.id, names.nameOf(characterClass.id.content), pitchOf(characterClass),
            detail.joinToString("\n\n"), selected = characterClass == sheet.characterClass,
            recommended = characterClass == suggested, icon = classPicture(characterClass.id.content.name),
            picture = words.classPicture(characterClass.id.content, null)?.path,
        )
    }

    private fun background(background: Background, sheet: Sheet, suggested: Background?): Creation.Choice {
        val any = background.abilities.size == Ability.entries.size
        val abilities = Ability.entries.filter { it in background.abilities }
        val feat = background.feat
        val summary = (if (any) "Any abilities" else abilities.joinToString(", ") { it.short }) + " · " +
            (feat?.let { names.nameOf(it.id.content) } ?: "an Origin feat")
        val detail = listOfNotNull(
            "Abilities: ${if (any) "any" else abilities.joinToString(", ") { it.words }}",
            "Skills: ${background.skills.joinToString(", ") { it.words }}",
            background.tool?.let { "Tool: ${names.nameOf(it)}" },
            feat?.let { inPlayLine(it.id.content) },
        )
        return Creation.Choice(
            SheetChange.ChooseBackground(background).option.id, names.nameOf(background.id), summary,
            detail.joinToString("\n\n"), selected = background == sheet.background, recommended = background == suggested,
        )
    }

    private fun abilities(sheet: Sheet): List<Creation.Group> {
        fun method(method: ScoreMethod, label: String, summary: String) = Creation.Choice(
            SheetChange.ChooseMethod(method).option.id, label, summary, null, selected = sheet.method == method,
            recommended = method == ScoreMethod.Standard,
        )
        val methods = listOf(
            method(ScoreMethod.Standard, "Standard array", ScoreMethod.STANDARD_ARRAY.joinToString(", ")),
            method(ScoreMethod.PointBuy, "Point buy", "${ScoreMethod.POINT_BUY_BUDGET} points"),
        )
        val suggested = recommendedIncrease(sheet.characterClass, sheet.background)
        val raises = sheet.background.increases().map { increase ->
            Creation.Choice(
                SheetChange.ChooseIncrease(increase).option.id,
                increase.entries.joinToString(", ") { (ability, amount) -> "+$amount ${ability.short}" }, null, null,
                selected = increase == sheet.increase, recommended = increase == suggested,
            )
        }
        return listOf(
            Creation.Group("How to set your scores", null, Creation.Group.Layout.Segmented, methods, folded = false),
            Creation.Group("${names.nameOf(sheet.background.id)} raises", null, Creation.Group.Layout.Chips, raises, folded = false),
        )
    }

    private fun cards(title: String, note: String, choices: List<Creation.Choice>) =
        Creation.Group(title, note, Creation.Group.Layout.Cards, choices, folded = false)

    /** A feature by its name, how much of it is in play and its text: "Second Wind (in play). As a Bonus Action, …". */
    private fun featureLine(feature: Feature): String = inPlayLine(feature.id.content)

    private fun inPlayLine(entry: ContentId): String =
        "${names.nameOf(entry)} (${(words.inPlay(entry) ?: InPlay.TextOnly).words.lowercase()}). ${words.text(entry).orEmpty()}"

    private fun listed(items: List<String>): String = items.ifEmpty { listOf("None") }.joinToString(", ")
}

/** These scores with each of [changed] set to its value. */
private fun AbilityScores.with(changed: Map<Ability, Int>): AbilityScores {
    fun score(ability: Ability) = changed[ability]?.let { Ability.Score.of(it) } ?: this[ability]
    return AbilityScores(
        score(Ability.Strength), score(Ability.Dexterity), score(Ability.Constitution), score(Ability.Intelligence),
        score(Ability.Wisdom), score(Ability.Charisma),
    )
}
