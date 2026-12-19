package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.fog.unseenFoe
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

/** How the player is told who and what is meant: creatures, the characters they play, and what effects come from. */
internal class Names(private val rulebook: Rulebook, private val words: ContentWords) {
    /**
     * What [id] is called at [state]: a monster by its stat block's name, numbered when more than one of it is in the
     * run, in the order they joined; a character by the name it goes by, or, in a save from before names were kept, by
     * the hero of the pregen it was chosen as or, from before that was kept, of the pregen its build is; a character
     * that goes by no name, of a class with no hero's name, by its species and class; anyone else by its id.
     */
    fun of(id: ActorId, state: DndState): String {
        val actor = state.actors[id] ?: return id.value
        actor.monster?.let { monster ->
            val name = words.name(monster.content) ?: return id.value
            val same = state.actors.values.filter { it.monster == monster }
            return if (same.size > 1) "$name ${same.indexOf(actor) + 1}" else name
        }
        return actor.name ?: actor.pregen?.let(::heroOf) ?: actor.build?.let { heroOf(it) ?: kindOf(it) } ?: id.value
    }

    /** The hero who plays [pregen], or the pregen's own name when it names none; null when the run has no such pregen. */
    fun heroOf(pregen: Pregen.Id): String? =
        rulebook.pregens.find { it.id == pregen }?.let { it.hero ?: it.name }

    /** Whether [id] is a foe the party does not see now. */
    fun unseen(id: ActorId, state: DndState): Boolean = state.unseenFoe(id, rulebook)

    /**
     * The hero who plays [build]: that of the pregen it is, or grew from by taking more levels, or the pregen's own
     * name when it names no hero; null when it is no pregen's.
     */
    fun heroOf(build: CharacterBuild): String? = rulebook.pregens.find { it.build.grewInto(build) }?.let { heroOf(it.id) }

    /** What [actor]'s action [id] is called at [state]: its weapon, its spell, the stat block's own action, or a bare hand. */
    fun actionOf(actor: ActorId, id: KnownAction.Id, state: DndState): String = when (id) {
        is KnownAction.Id.Printed -> state.actors[actor]?.monster?.let(rulebook::monster)?.actions?.getOrNull(id.index)
            ?.name ?: "an action"
        is KnownAction.Id.Wielded -> nameOf(id.weapon)
        is KnownAction.Id.Thrown -> "Throw ${nameOf(id.weapon)}"
        KnownAction.Id.UnarmedStrike -> "Unarmed Strike"
        is KnownAction.Id.Cast -> nameOf(id.spell.content)
    }

    /** What [build] is: its species and the class it began in, "Human Fighter". */
    fun kindOf(build: CharacterBuild): String =
        "${nameOf(build.species.id)} ${nameOf(build.levels.first().characterClass.id.content)}"

    /** What content calls [entry], or its id when it has no such entry. */
    fun nameOf(entry: ContentId): String = words.name(entry) ?: entry.toString()

    /**
     * What an effect's [source] is called: a tactic or a weapon's mastery by its own word, a monster's aura or burst by
     * its trait, a spell or a feature by its name, and "an effect" when the content names none of these.
     */
    fun sourceOf(source: ActiveEffect.Source): String {
        val text = source.toString()
        TACTIC_KINDS.firstOrNull { text.startsWith(it) }?.let { kind ->
            val word = text.removePrefix(kind)
            if (word.isNotEmpty()) return word.replaceFirstChar(Char::uppercaseChar)
        }
        TRAIT.matchEntire(text)?.let { return it.groupValues[1] }
        val entry = text.replace(KIND, "").replace(USE, "")
        return ContentId.parse(entry)?.let(words::name) ?: "an effect"
    }

    private companion object {
        val TACTIC_KINDS = listOf("tactic:", "mastery:")
        val TRAIT = Regex("^(?:aura|burst):(.+)$")
        val KIND = Regex("^(spell|feature):")
        val USE = Regex("(?::(?:\\d+|free|lethargy))+$")
    }
}

/** Whether this creature is on the party's side. */
internal val Actor.ofTheParty: Boolean get() = side == Actor.Side.Party

/** Whether [build] is this one, or this one with more levels taken. */
private fun CharacterBuild.grewInto(build: CharacterBuild): Boolean =
    base == build.base && species == build.species && background == build.background &&
        backgroundIncrease == build.backgroundIncrease && build.levels.take(levels.size) == levels
