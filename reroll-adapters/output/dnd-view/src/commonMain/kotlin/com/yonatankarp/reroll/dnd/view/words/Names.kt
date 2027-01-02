package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.fog.unseenFoe
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.playedStatBlock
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

    /**
     * What the DM calls [id] at [state] in a short sentence: a monster as "the" and the last word of its stat block's
     * name ("the chief"), anyone else by the first word of what [of] calls it ("Corin").
     */
    fun shortOf(id: ActorId, state: DndState): String {
        state.actors[id]?.monster?.let { monster -> words.name(monster.content)?.let { return "the ${it.substringAfterLast(' ').lowercase()}" } }
        return of(id, state).substringBefore(' ')
    }

    /**
     * What the DM calls the thing [actor]'s action [id] is made with at [state], in lower case: its weapon, thrown or in
     * hand, its spell, or the stat block's own action by their names ("dagger", "fire bolt", "scimitar"), a bare hand a
     * fist, and an action its stat block does not print a blow.
     */
    fun nounOf(actor: ActorId, id: KnownAction.Id, state: DndState): String = when (id) {
        is KnownAction.Id.Printed -> state.actors[actor]?.playedStatBlock(rulebook)?.action(id.index)?.name?.lowercase() ?: BLOW
        is KnownAction.Id.Wielded -> nameOf(id.weapon).lowercase()
        is KnownAction.Id.Thrown -> nameOf(id.weapon).lowercase()
        KnownAction.Id.UnarmedStrike -> "fist"
        is KnownAction.Id.Cast -> nameOf(id.spell.content).lowercase()
    }

    /** What [actor]'s action [id] is called at [state]: its weapon, its spell, the stat block's own action, or a bare hand. */
    fun actionOf(actor: ActorId, id: KnownAction.Id, state: DndState): String = when (id) {
        is KnownAction.Id.Printed -> state.actors[actor]?.playedStatBlock(rulebook)?.action(id.index)
            ?.name ?: "an action"
        is KnownAction.Id.Wielded -> nameOf(id.weapon)
        is KnownAction.Id.Thrown -> "Throw ${nameOf(id.weapon)}"
        KnownAction.Id.UnarmedStrike -> "Unarmed Strike"
        is KnownAction.Id.Cast -> nameOf(id.spell.content)
    }

    /**
     * What the stat block [actor] plays at [state] (its form's, or its own in the shape it is in) calls its action
     * printed at [place]; null where it has none printed there.
     */
    fun printedOf(actor: ActorId, place: Int, state: DndState): String? =
        state.actors[actor]?.playedStatBlock(rulebook)?.nameAt(place)

    /** What [build] is: its species and the class it began in, "Human Fighter". */
    fun kindOf(build: CharacterBuild): String =
        "${nameOf(build.species.id)} ${nameOf(build.levels.first().characterClass.id.content)}"

    /**
     * What the object [id] on the fight's map at [state] is called, as a sentence names it after a verb: the name its map
     * gives it, or else its id, its words spaced ("the line north").
     */
    fun objectOf(id: MapObject.Id, state: DndState): String =
        state.combat?.thing(id)?.of?.name ?: "the ${id.value.replace('-', ' ').replace('_', ' ')}"

    /** What content calls [entry], or its id when it has no such entry. */
    fun nameOf(entry: ContentId): String = words.name(entry) ?: entry.toString()

    /**
     * What an effect's [source] is called: a tactic or a weapon's mastery by its own word, a spell or a feature by its
     * name, and "an effect" when the content names none of these.
     */
    fun sourceOf(source: ActiveEffect.Source): String = when (val origin = source.origin) {
        is ActiveEffect.Source.Origin.Tactic -> origin.word.replaceFirstChar(Char::uppercaseChar)
        is ActiveEffect.Source.Origin.Mastery -> origin.word.replaceFirstChar(Char::uppercaseChar)
        is ActiveEffect.Source.Origin.Entry -> words.name(origin.id)
        ActiveEffect.Source.Origin.Unnamed -> null
    } ?: AN_EFFECT

    private companion object {
        const val AN_EFFECT = "an effect"
    }
}

/** Whether this creature is on the party's side. */
internal val Actor.ofTheParty: Boolean get() = side == Actor.Side.Party

/** Whether [build] is this one, or this one with more levels taken. */
private fun CharacterBuild.grewInto(build: CharacterBuild): Boolean =
    base == build.base && species == build.species && background == build.background &&
        backgroundIncrease == build.backgroundIncrease && build.levels.take(levels.size) == levels

/** What the DM calls an attack made with nothing it can name. */
internal const val BLOW = "blow"
