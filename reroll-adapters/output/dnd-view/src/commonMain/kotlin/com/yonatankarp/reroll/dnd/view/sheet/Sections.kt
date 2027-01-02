package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.MartialArtsBar
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.alreadyWardedBy
import com.yonatankarp.reroll.dnd.system.armorClass
import com.yonatankarp.reroll.dnd.system.atHand
import com.yonatankarp.reroll.dnd.system.castingBetweenFights
import com.yonatankarp.reroll.dnd.system.castsBetweenFights
import com.yonatankarp.reroll.dnd.system.checkBonus
import com.yonatankarp.reroll.dnd.system.initiativeBonus
import com.yonatankarp.reroll.dnd.system.isProficientInSavesOf
import com.yonatankarp.reroll.dnd.system.knownActions
import com.yonatankarp.reroll.dnd.system.martialArtsBar
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.system.numbers
import com.yonatankarp.reroll.dnd.system.saveBonus
import com.yonatankarp.reroll.dnd.system.spellAbility
import com.yonatankarp.reroll.dnd.system.spellModifier
import com.yonatankarp.reroll.dnd.system.spells
import com.yonatankarp.reroll.dnd.system.walkingSpeed
import com.yonatankarp.reroll.dnd.view.choice.FightFigures
import com.yonatankarp.reroll.dnd.view.choice.SmallPrint
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.nameOn
import com.yonatankarp.reroll.dnd.view.words.short
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The sections of a character's sheet, in the order a sheet shows them: its combat numbers, Hit Points first, its abilities, what it
 * carries, the uses between fights (the rituals and, on the player's sheet, the companions' spells cast between
 * fights; higher slots stay empty), its saving throws and skills, its senses, its
 * attacks and actions, its spellcasting, cantrips and spells, the spells of its spellbook it has not prepared (for a class that keeps one), its features, and the picks and gifts it can change or
 * was granted (empty until those play).
 */
internal class Sections(private val rulebook: Rulebook, private val names: Names, private val words: ContentWords) {
    private val equipment = EquipmentRows(rulebook, names, words)

    fun of(actor: Actor, build: CharacterBuild, state: DndState): List<Sheet.Section> {
        val print = SmallPrint(rulebook, words, actor)
        val figures = FightFigures(rulebook, actor, names, state)
        val cast = actor.spells(rulebook)
        // Every spell learned and prepared, in the order learned, those for the story only too, then those its features
        // keep prepared.
        val unprepared = build.unpreparedWith(actor.prepared)
        val spells = build.learnedSpells.filter { learned ->
            when (learned) {
                is Spell -> learned in cast
                is StorySpell -> learned.id !in unprepared
            }
        } + cast.filter { spell -> build.learnedSpells.none { it.id == spell.id } }
        return listOf(
            Sheet.Section("Combat", Sheet.Section.Layout.Boxes, null, combat(actor, build)),
            Sheet.Section("Abilities", Sheet.Section.Layout.Shields, null, abilities(build)),
            list("Equipment", equipment.of(actor, build, state)),
            list("Rituals", rituals(actor, cast, state)),
            list("Higher slots", emptyList()),
            list("Companions' help", companionsHelp(actor, state)),
            Sheet.Section("Saving throws", Sheet.Section.Layout.Marks, PROFICIENT, saves(actor, build)),
            Sheet.Section("Skills", Sheet.Section.Layout.Marks, PROFICIENT, skills(actor, build)),
            list("Senses", listOf(Sheet.Row("Passive Perception", "${PASSIVE + actor.checkBonus(Ability.Wisdom, Skill.Perception, rulebook)}"))),
            list("Attacks and actions", actions(actor, build, print, figures, state)),
            list("Spellcasting", casting(actor, build)),
            list("Cantrips", spells.filter { it.level.isCantrip }.map { spell -> spellRow(spell, print, figures) { castAnswer(actor, it, ritual = false, state) } }),
            list("Spells", spells.filterNot { it.level.isCantrip }.map { spell -> levelledRow(spell, print, figures) { castAnswer(actor, it, ritual = false, state) } }),
        ) + spellbook(build, unprepared, print, figures) + listOf(
            list(
                "Features",
                build.granted.map { feature ->
                    val entry = feature.id.content
                    Sheet.Row(feature.nameOn(build), words.inPlay(entry)?.words.orEmpty(), words.text(entry))
                },
            ),
            list("Picks", emptyList()),
            list("Granted", emptyList()),
        )
    }

    private fun combat(actor: Actor, build: CharacterBuild): List<Sheet.Row> {
        val temp = if (actor.tempHp > 0) ", +${actor.tempHp} temp" else ""
        return listOf(
            Sheet.Row("Hit Points", "${actor.hp}", note = "of ${actor.maxHp(rulebook)}$temp"),
            Sheet.Row("Armor Class", "${actor.armorClass(rulebook)}"),
            Sheet.Row("Speed", "${actor.walkingSpeed(rulebook)}", note = "feet"),
            Sheet.Row("Initiative", signed(actor.initiativeBonus(build, rulebook))),
            Sheet.Row("Proficiency", signed(build.proficiency)),
            Sheet.Row("Hit Dice", hitDiceLeft(actor, build), note = "of ${build.level.value}"),
        )
    }

    /** The Hit Dice not spent yet, spent in the order the levels were taken: "1d10 + 2d8", or "none". */
    private fun hitDiceLeft(actor: Actor, build: CharacterBuild): String {
        val left = build.hitDice.drop(actor.spent[Actor.Resource.HitDice])
        return left.groupingBy { it }.eachCount().entries.joinToString(" + ") { (die, count) -> "${count}d${die.die.sides}" }
            .ifEmpty { "none" }
    }

    private fun abilities(build: CharacterBuild): List<Sheet.Row> = Ability.entries.map { ability ->
        val score = build.abilities[ability]
        Sheet.Row(ability.short, signed(score.modifier), note = "${score.value}")
    }

    private fun saves(actor: Actor, build: CharacterBuild): List<Sheet.Row> = Ability.entries.map { ability ->
        Sheet.Row(ability.words, signed(actor.saveBonus(ability, rulebook)), marked = build.isProficientInSavesOf(ability))
    }

    private fun skills(actor: Actor, build: CharacterBuild): List<Sheet.Row> = Skill.entries.sortedBy { it.words }.map { skill ->
        Sheet.Row(
            skill.words, signed(actor.checkBonus(skill.ability, skill, rulebook)), note = skill.ability.short,
            marked = skill in build.skills,
        )
    }

    /** A spell with its level after its name: "Shield (1)". */
    private fun levelledRow(spell: ListedSpell, print: SmallPrint, figures: FightFigures, answer: (Spell) -> Sheet.Answer?): Sheet.Row =
        spellRow(spell, print, figures, answer).let { it.copy(label = "${it.label} (${spell.level.value})") }

    /**
     * The spells its spellbook holds that it has not prepared, [unprepared], in the order learned, each with its level;
     * no section for a character whose classes keep no spellbook. None is ready, so none is cast between fights.
     */
    private fun spellbook(build: CharacterBuild, unprepared: Set<Spell.Id>, print: SmallPrint, figures: FightFigures): List<Sheet.Section> =
        if (build.classes.none { it.spellbook.isNotEmpty() }) {
            emptyList()
        } else {
            listOf(list("Spellbook", build.learnedSpells.filter { it.id in unprepared }.map { levelledRow(it, print, figures) { null } }))
        }

    /**
     * A spell by its name, with what it does in a line and its details; one learned for the story only rolls nothing. On
     * the player's sheet, one ready that does something between fights answers by casting it then ([answer]).
     */
    private fun spellRow(spell: ListedSpell, print: SmallPrint, figures: FightFigures, answer: (Spell) -> Sheet.Answer?): Sheet.Row = when (spell) {
        is Spell -> Sheet.Row(
            names.nameOf(spell.id.content), figures.summary(spell), print.spell(spell),
            answer = answer(spell),
        )
        is StorySpell -> Sheet.Row(names.nameOf(spell.id.content), "", print.story(spell.id.content))
    }

    /** On the player's sheet, its spells with the Ritual tag that do something between fights, each cast as a ritual. */
    private fun rituals(actor: Actor, cast: List<Spell>, state: DndState): List<Sheet.Row> = cast.filter { it.ritual }.mapNotNull { spell ->
        castAnswer(actor, spell, ritual = true, state)?.let { Sheet.Row(names.nameOf(spell.id.content), "Ritual", answer = it) }
    }

    /**
     * On the player's sheet, what each companion can cast between fights now, by its name and the spell's, "Bram:
     * Cure Wounds", as a ritual where it says so; the sheet the player answers from holds the party's casts.
     */
    private fun companionsHelp(actor: Actor, state: DndState): List<Sheet.Row> =
        if (actor.id != ActorId.PLAYER) emptyList() else state.castsBetweenFights(rulebook).filter { it.caster != actor.id }.map { cast ->
            val name = names.nameOf(cast.spell.id.content)
            Sheet.Row(
                "${names.of(cast.caster, state)}: $name", if (cast.ritual) "Ritual" else "",
                answer = Sheet.Answer(cast.option.id, if (cast.ritual) "Cast as a ritual" else "Cast", if (cast.ritual) RITUAL_HINT else CAST_HINT),
            )
        }

    /**
     * On the player's sheet, the answer that casts [spell] between fights, as a ritual where [ritual] says; its hint says
     * why it is greyed where the ward is already on everyone it could ward.
     */
    private fun castAnswer(actor: Actor, spell: Spell, ritual: Boolean, state: DndState): Sheet.Answer? =
        if (actor.id != ActorId.PLAYER || !spell.castsBetweenFights) null else Sheet.Answer(
            castingBetweenFights(actor.id, spell.id, ritual),
            if (ritual) "Cast as a ritual" else "Cast",
            when {
                state.alreadyWardedBy(actor.id, spell, rulebook) -> ALREADY_WARDED
                ritual -> RITUAL_HINT
                else -> CAST_HINT
            },
        )

    /**
     * What it can do on a turn but cast a spell: its weapons, drinking each potion at hand, its features' uses, each by the
     * way it is used where a feature has a name for it, "Channel Divinity (Divine Spark, Radiant)", then an Unarmed Strike.
     */
    private fun actions(actor: Actor, build: CharacterBuild, print: SmallPrint, figures: FightFigures, state: DndState): List<Sheet.Row> {
        val (unarmed, attacks) = actor.knownActions(rulebook).filterNot { it.id.isSpell }
            .partition { it.id == KnownAction.Id.UnarmedStrike }
        val row = { known: KnownAction ->
            Sheet.Row(names.actionOf(actor.id, known.id, state), figures.summary(known.id), print.action(known.id))
        }
        val uses = build.granted.flatMap { feature ->
            feature.activations.map { use ->
                val name = feature.nameOn(build, use.label?.let { "${feature.name} ($it)" } ?: feature.name)
                val barred = if (use.effect == Feature.Activation.Effect.UnarmedStrike) actor.martialArtsBar(rulebook)?.let(::whyBarred) else null
                // A barred strike shows only why (owner, #308): no numbers for an attack it cannot make.
                if (barred != null) {
                    Sheet.Row(name, "", barred = barred)
                } else {
                    Sheet.Row(name, figures.summary(use.effect), print.numbers(use.effect))
                }
            }
        }
        val drinks = actor.atHand().distinct().filter { rulebook.item(it)?.healing != null }.map { potion ->
            Sheet.Row("Drink ${names.nameOf(potion)}", "", print.drink(potion))
        }
        return attacks.map(row) + drinks + uses + unarmed.map(row)
    }

    /** Its spellcasting ability, save DC and attack bonus, and the slots of each level it has left, "●●○". */
    private fun casting(actor: Actor, build: CharacterBuild): List<Sheet.Row> {
        val ability = actor.spellAbility(rulebook) ?: return emptyList()
        val slots = build.spellSlots.counts.mapIndexedNotNull { index, max ->
            val left = max - actor.spent[Actor.Resource.SpellSlot(index + 1)]
            if (max > 0) Sheet.Row("Level ${index + 1} slots", FULL.repeat(left) + EMPTY.repeat(max - left)) else null
        }
        return listOf(
            Sheet.Row("Ability", ability.words),
            Sheet.Row("Save DC", "${actor.numbers(rulebook).spellSaveDc}"),
            Sheet.Row("Attack", signed(build.proficiency + actor.spellModifier(rulebook))),
        ) + slots
    }

    private fun list(title: String, rows: List<Sheet.Row>) = Sheet.Section(title, Sheet.Section.Layout.List, null, rows)

    private companion object {
        const val PROFICIENT = "proficient"
        const val PASSIVE = 10
        const val FULL = "●"
        const val EMPTY = "○"
        const val CAST_HINT = "Cast between choices, outside a fight, on someone it helps"
        const val RITUAL_HINT = "Cast as a ritual, with no slot, where the party can rest"
        const val ALREADY_WARDED = "Already warded"
    }
}

/** A number with its sign, "+3" or "-1". */
internal fun signed(number: Int): String = if (number < 0) "$number" else "+$number"

/** Why a Martial Arts strike cannot be made while [bar] holds, as its sheet row's greyed hint says. */
private fun whyBarred(bar: MartialArtsBar): String = when (bar) {
    MartialArtsBar.Armour -> "Not while wearing armour"
    MartialArtsBar.Shield -> "Not while holding a Shield"
    MartialArtsBar.NonMonkWeapon -> "Not while wielding a non-Monk weapon"
}
