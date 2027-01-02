package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.armorClass
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.calledBy
import com.yonatankarp.reroll.dnd.view.words.likenessOf
import com.yonatankarp.reroll.dnd.view.words.mark
import com.yonatankarp.reroll.dnd.view.words.reads
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The party's sheets: the player's first, then each other member who plays a character, in the order they joined;
 * none until the player has a character. Each says who it is, what it is, its Hit Points and Armor Class, how it
 * stands, its sections, its Hit Points left of its maximum, and the picture it is shown by, the same as its token's on
 * the board.
 */
internal class Sheets(private val rulebook: Rulebook, private val names: Names, private val words: ContentWords) {
    private val sections = Sections(rulebook, names, words)

    fun of(state: DndState): List<Sheet> {
        val player = state.actors[ActorId.PLAYER]
        if (player?.build == null) return emptyList()
        val others = state.actors.values.filter { it.id != ActorId.PLAYER }
        return (listOf(player) + others).mapNotNull { actor ->
            actor.build?.takeIf { actor.side == Actor.Side.Party }?.let { sheetOf(actor, it, state) }
        }
    }

    private fun sheetOf(actor: Actor, build: CharacterBuild, state: DndState): Sheet {
        val classes = build.classLevels.entries.joinToString(" / ") { (characterClass, level) ->
            "${names.nameOf(characterClass.content)} ${level.value}"
        }
        val subclasses = build.levels.flatMap { it.answers }.mapNotNull(::subclassOf)
        // Experience is the party's, shown on the player's sheet.
        val xp = if (actor.id == ActorId.PLAYER) state.xp.value else 0
        val subtitle = listOfNotNull(
            "${names.nameOf(build.species.id)} $classes",
            subclasses.takeIf { it.isNotEmpty() }?.joinToString(", "),
            names.nameOf(build.background.id),
            "Level ${build.level.value}, $xp XP",
        ).joinToString(" · ")
        val most = actor.maxHp(rulebook)
        val summary = listOf(
            Sheet.Row("HP", "${actor.hp}/$most"),
            Sheet.Row("AC", "${actor.armorClass(rulebook)}"),
        )
        return Sheet(
            actor.id, names.of(actor.id, state), subtitle, summary, tags(actor), sections.of(actor, build, state), nextFight(actor, state),
            words.likenessOf(actor)?.path,
            Sheet.Health(actor.hp.coerceIn(0, most), most),
        )
    }

    /** How it stands and the effects on it, each by what it is called. */
    private fun tags(actor: Actor): List<String> =
        standing(actor) + actor.effects.filter { it.mark == null }.map { it.calledBy(names) }.distinct()

    /** The conditions the story left it for the next fight, each by its mark. */
    private fun nextFight(actor: Actor, state: DndState): List<String> =
        state.pending.filter { it.actor == actor.id }.map { it.condition.reads }.distinct()

    /** How it stands: dying, stable or dead, its marks, its Exhaustion and its Concentration. */
    fun standing(actor: Actor): List<String> = listOfNotNull(status(actor)) +
        actor.effects.mapNotNull { it.mark }.distinct() +
        listOfNotNull(actor.exhaustion.levels.takeIf { it > 0 }?.let { "exhaustion $it" }) +
        listOfNotNull(actor.concentratingOn?.let { "concentrating on ${names.sourceOf(it)}" })

    private fun status(actor: Actor): String? = when {
        actor.isDead -> "dead"
        actor.isStable -> "stable"
        actor.isDown -> "dying"
        else -> null
    }
}

/** The name of the subclass [answer] chose; null for any other answer. */
private fun subclassOf(answer: CharacterBuild.Answer): String? = when (answer) {
    is CharacterBuild.Answer.Subclass -> answer.subclass.name
    is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Abilities,
    is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Spells, is CharacterBuild.Answer.WeaponMastery,
    is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility,
    is CharacterBuild.Answer.Invocation,
    -> null
}
