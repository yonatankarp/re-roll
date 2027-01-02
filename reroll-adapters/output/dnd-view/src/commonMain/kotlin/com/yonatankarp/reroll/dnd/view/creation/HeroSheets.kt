package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Sheet.Row
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.Sheet
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.system.armorClass
import com.yonatankarp.reroll.dnd.system.heroName
import com.yonatankarp.reroll.dnd.system.initiativeBonus
import com.yonatankarp.reroll.dnd.system.made
import com.yonatankarp.reroll.dnd.system.walkingSpeed
import com.yonatankarp.reroll.dnd.view.sheet.signed
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.short
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The hero sheet as a step of making a hero: its parts along the top, each but the one looked at a way back to it; the
 * part looked at, with its choices; the hero as the sheet makes them; the review of every choice on the last part; and
 * the way on, to the next part or into the adventure; and on the name's part, the name to type. A hero goes by the
 * name typed, else the one its class suggests, else its species and class; from the class's part on, it is pictured as
 * the content shows a hero of its class and species, its initial standing in before.
 */
internal class HeroSheets(private val rulebook: Rulebook, private val names: Names, private val words: ContentWords) {
    private val origins = OriginGroups(rulebook, names, words)
    private val picks = PickGroups(rulebook, names, words)

    fun of(resume: MakeHero, state: DndState): Creation {
        val sheet = resume.sheet
        val offered = resume.options.map { it.id }.toSet()
        fun offering(change: SheetChange): Option.Id? = change.option.id.takeIf { it in offered }
        val steps = Sheet.Section.entries.map { section ->
            val status = when {
                section == sheet.at -> Creation.Step.Status.Current
                section < sheet.at -> Creation.Step.Status.Done
                else -> Creation.Step.Status.Todo
            }
            Creation.Step(section.title, status, offering(SheetChange.Look(section)))
        }
        val next = sheet.at.next?.let { Creation.Next("Next: ${it.title}", SheetChange.Next(it).option.id) }
            ?: SheetChange.Accept.option.let { Creation.Next(it.label, it.id) }
        val groups = when (sheet.at) {
            Sheet.Section.Species, Sheet.Section.Class, Sheet.Section.Background, Sheet.Section.Abilities ->
                origins.of(sheet)
            Sheet.Section.Skills -> picks.of(sheet)
            Sheet.Section.Name, Sheet.Section.Review -> emptyList()
        }
        val steppers = if (sheet.at == Sheet.Section.Abilities) origins.steppers(sheet, offered) else null
        val review = if (sheet.at == Sheet.Section.Review) review(sheet, ::offering) else emptyList()
        return Creation(
            steps = steps, heading = sheet.at.title, intro = INTROS[sheet.at], choices = emptyList(),
            summary = emptyList(), doors = emptyList(), groups = groups, steppers = steppers, hero = hero(sheet, state),
            review = review, next = next,
            name = Creation.Name(nameOf(sheet), SheetChange.Name.PREFIX, SheetChange.Name.TYPED)
                .takeIf { sheet.at == Sheet.Section.Name },
        )
    }

    /** The hero the sheet makes: its numbers, its scores, and what it plays like, is good at, casts and carries. */
    private fun hero(sheet: Sheet, state: DndState): Creation.Hero {
        val chosen = rulebook.made(sheet)
        val actor = state.apply(chosen).actors.getValue(ActorId.PLAYER)
        val build = chosen.build
        val looks = looksOf(sheet)
        val numbers = listOf(
            Row("HP", "${chosen.hp}"),
            Row("AC", "${actor.armorClass(rulebook)}"),
            Row("Speed", "${actor.walkingSpeed(rulebook)} ft"),
            Row("Initiative", signed(actor.initiativeBonus(build, rulebook))),
        )
        val abilities = Ability.entries.map { ability ->
            val score = build.abilities[ability]
            Row(ability.short, signed(score.modifier), note = "${score.value}")
        }
        val spells = sheet.picks.values.flatten().mapNotNull { it.spellName() }
        val gear = chosen.inventory.map(names::nameOf)
        val strengths = listOfNotNull(
            pitchOf(sheet.characterClass),
            "Good at ${build.skills.joinToString(", ") { it.words }}",
            spells.takeIf { it.isNotEmpty() }?.let { "Spells: ${it.joinToString(", ")}" },
            gear.takeIf { it.isNotEmpty() }?.let { "Carries ${it.joinToString(", ")}" },
        )
        val subtitle = "Level 1 $looks · ${names.nameOf(sheet.background.id)}"
        // The class is the sheet's own from its part on; on the species' part before it, it is only the one suggested.
        val picture = if (sheet.at >= Sheet.Section.Class) words.classPicture(sheet.characterClass.id.content, sheet.species.id)?.path else null
        return Creation.Hero(nameOf(sheet), subtitle, numbers, abilities, strengths, picture)
    }

    /** Every choice on the sheet, each with the part to change it on. */
    private fun review(sheet: Sheet, offering: (SheetChange) -> Option.Id?): List<Creation.Review> {
        fun change(section: Sheet.Section) = offering(SheetChange.Look(section))
        val scores = Ability.entries.joinToString(" · ") { "${it.short} ${sheet.base[it].value + (sheet.increase[it] ?: 0)}" }
        val skills = sheet.background.skills.toList() + sheet.picks.values.flatten().mapNotNull { it.skill() } +
            sheet.originPicks.values.flatten().mapNotNull { it.skill() }
        val others = sheet.picks.values.flatten().mapNotNull { it.named() } +
            sheet.originPicks.values.flatten().mapNotNull { it.named() }
        return listOfNotNull(
            Creation.Review("Name", nameOf(sheet), change(Sheet.Section.Name)),
            Creation.Review("Species", names.nameOf(sheet.species.id), change(Sheet.Section.Species)),
            Creation.Review("Class", names.nameOf(sheet.characterClass.id.content), change(Sheet.Section.Class)),
            Creation.Review("Background", names.nameOf(sheet.background.id), change(Sheet.Section.Background)),
            Creation.Review("Abilities", scores, change(Sheet.Section.Abilities)),
            Creation.Review("Skills", skills.joinToString(", ") { it.words }, change(Sheet.Section.Skills)),
            others.takeIf { it.isNotEmpty() }?.let {
                Creation.Review("Spells & picks", it.joinToString(", "), change(Sheet.Section.Skills))
            },
        )
    }

    /** What the hero goes by: the name typed, else the one its class suggests, else its species and class. */
    private fun nameOf(sheet: Sheet): String = sheet.name ?: sheet.characterClass.heroName ?: looksOf(sheet)

    /** The hero by species and class, as "Elf Wizard". */
    private fun looksOf(sheet: Sheet): String =
        "${names.nameOf(sheet.species.id)} ${names.nameOf(sheet.characterClass.id.content)}"

    private fun Pick.spellName(): String? = when (this) {
        is Pick.LearnedSpell -> names.nameOf(spell.id.content)
        is Pick.Proficiency, is Pick.Expertise, is Pick.FightingStyle, is Pick.Invocation, is Pick.Subclass,
        is Pick.Mastery, is Pick.Variant, is Pick.GeneralFeat, is Pick.Increase,
        -> null
    }

    private fun Pick.skill() = when (this) {
        is Pick.Proficiency -> skill
        is Pick.LearnedSpell, is Pick.Expertise, is Pick.FightingStyle, is Pick.Invocation, is Pick.Subclass,
        is Pick.Mastery, is Pick.Variant, is Pick.GeneralFeat, is Pick.Increase,
        -> null
    }

    private fun OriginPick.skill() = when (this) {
        is OriginPick.Proficiency -> skill
        is OriginPick.Lineage, is OriginPick.OriginFeat, is OriginPick.SpellAbility -> null
    }

    /** A pick of an entry by the entry's name; none for a skill, an Expertise or a variant. */
    private fun Pick.named(): String? = when (this) {
        is Pick.LearnedSpell -> names.nameOf(spell.id.content)
        is Pick.FightingStyle -> names.nameOf(feat.id.content)
        is Pick.GeneralFeat -> names.nameOf(feat.id.content)
        is Pick.Invocation -> names.nameOf(invocation.feature.id.content)
        is Pick.Subclass -> subclass.name
        is Pick.Mastery -> names.nameOf(weapon)
        is Pick.Proficiency, is Pick.Expertise, is Pick.Variant, is Pick.Increase -> null
    }

    private fun OriginPick.named(): String? = when (this) {
        is OriginPick.Lineage -> names.nameOf(lineage.id.content)
        is OriginPick.OriginFeat -> names.nameOf(feat.id.content)
        is OriginPick.Proficiency, is OriginPick.SpellAbility -> null
    }

    private companion object {
        val INTROS = mapOf(
            Sheet.Section.Name to "Call your hero anything you like.",
            Sheet.Section.Review to "Here's your hero. Change anything, or begin.",
        )
    }
}

/** The part's title along the top of the sheet. */
internal val Sheet.Section.title: String
    get() = when (this) {
        Sheet.Section.Species -> "Species"
        Sheet.Section.Class -> "Class"
        Sheet.Section.Background -> "Background"
        Sheet.Section.Abilities -> "Abilities"
        Sheet.Section.Skills -> "Skills & spells"
        Sheet.Section.Name -> "Name"
        Sheet.Section.Review -> "Review"
    }
