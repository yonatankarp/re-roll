package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.kernel.system.SystemResult

// Casting between fights: a party member's spell that does something outside a fight, cast between a scene's choices
// from the sheet, on a member of the party it helps. It costs what it costs in a fight but the part of a turn, and it
// reaches anyone in the party, who can walk over to be touched. A spell with the Ritual tag may also be cast as a
// ritual, with no slot, where the scene leaves the time its ten minutes more take.
// shortcut: a spell is cast with its lowest slot left, never a higher one; offer higher slots once the sheet can pick one.
// shortcut: a wizard casts a ritual only once it has it prepared, as every caster does, not from its whole spellbook as
// Ritual Adept lets it; read the ritualAdept passive over the spellbook.
// shortcut: a ritual's ten minutes more pass no time on the clock, which counts whole hours; it is offered only where the
// scene leaves time to rest.
// shortcut: only a spell cast with a slot or as a ritual is cast between fights, never a free cast or a feature's
// spell; offer those once a feature's uses can be spent outside a fight.

/**
 * What [caster] can cast between fights: its [spell], as a ritual where [ritual] says, on the members of the party it
 * helps ([targets]), in the party's order.
 */
class CastBetweenFights(val caster: ActorId, val spell: Spell, val ritual: Boolean, targets: List<ActorId>) {
    val targets: List<ActorId> = targets.toList()

    init {
        require(this.targets.isNotEmpty()) { "A spell is cast between fights only on someone it helps" }
        require(!ritual || spell.ritual) { "Only a spell with the Ritual tag is cast as a ritual" }
    }

    /** The answer between a scene's choices that casts it, labelled here by the ids; the view words it. */
    val option: Option
        get() = Option(castingBetweenFights(caster, spell.id, ritual), "Cast ${spell.id.content}${if (ritual) " as a ritual" else ""}")

    /** The story's effect that casts it. */
    val effect: DndEffect.CastBetween get() = DndEffect.CastBetween(caster, spell.id, ritual)
}

/** The answer, between a scene's choices, that has [caster] cast [spell] between fights, as a ritual where [ritual] says. */
fun castingBetweenFights(caster: ActorId, spell: Spell.Id, ritual: Boolean): Option.Id =
    Option.Id("${if (ritual) RITUAL else CAST}${caster.value}:${spell.content}")

/**
 * What the party can cast between a scene's choices, outside a fight: each member in the party's order that can cast,
 * conscious and with a character, each spell it has ready that does something then for someone in the party, with a slot
 * it has left (a cantrip with none), then as a ritual, with no slot, where it has the Ritual tag. A spell does something
 * between fights where it heals a member who is hurt and can regain Hit Points, or wards one wearing no armour and not
 * warded by it yet with a base Armor Class that lasts an hour or more; none of what a spell does only in a fight (an
 * attack, a save, a mark, bonuses held with Concentration) is cast between fights. None before the player has a character.
 */
fun DndState.castsBetweenFights(rulebook: Rulebook): List<CastBetweenFights> {
    if (combat != null || actors[ActorId.PLAYER]?.build == null) return emptyList()
    val members = partyMembers()
    return members.filter { it.hp > 0 && !it.isIncapacitated }.flatMap { caster ->
        caster.spells(rulebook).filter { hasMaterialFor(caster, it, rulebook) }.flatMap { spell ->
            val helped = helpedBy(caster, spell, members, rulebook)
            if (helped.isEmpty()) return@flatMap emptyList()
            listOfNotNull(
                if (caster.canCast(spell)) CastBetweenFights(caster.id, spell, ritual = false, helped) else null,
                if (spell.ritual && !caster.barredFromSpells) CastBetweenFights(caster.id, spell, ritual = true, helped) else null,
            )
        }
    }
}

// shortcut: a spell cast only between fights is offered only where the scene leaves time to rest, whatever its casting
// time, as a ritual is; offer one of a shorter casting time wherever the party is out of a fight once the clock counts minutes.

/**
 * What the party can cast between a scene's choices, as the answers to take from a sheet: a ritual, or a spell cast only
 * between fights, only where the scene leaves time to rest.
 */
internal fun DndState.sceneCastActions(rulebook: Rulebook): List<SceneAction<DndEffect>> =
    castsBetweenFights(rulebook).map { SceneAction(it.option, it.effect, needsRest = it.ritual || it.spell.onlyBetweenFights) }

/** The party's members with a character who are alive and not [away], who cast and are cast on between fights. */
private fun DndState.partyMembers(): List<Actor> =
    actors.values.filter { it.side == Actor.Side.Party && it.build != null && !it.isDead && it.id !in away }

/**
 * The members of the party [caster]'s [spell] would help between fights, among [members]: on the side it strikes,
 * of a creature type it names if it names any, each one it heals or wards ([helps]).
 */
private fun DndState.helpedBy(caster: Actor, spell: Spell, members: List<Actor>, rulebook: Rulebook): List<ActorId> {
    val given = (spell.resolves as? Automatic.Gives)?.takeIf { spell.castsBetweenFights } ?: return emptyList()
    return reachedBy(caster.id, spell, given.side, members, rulebook).filter { helps(it, spell, given.gift, rulebook) }.map { it.id }
}

/** The members among [members] that [caster]'s [spell] can reach, on [side] and of a creature type it names if it names any. */
private fun reachedBy(caster: ActorId, spell: Spell, side: Spell.Side, members: List<Actor>, rulebook: Rulebook): List<Actor> =
    members.filter {
        when (side) {
            Spell.Side.Foes -> false
            Spell.Side.Allies -> true
            Spell.Side.OtherAllies -> it.id != caster
            Spell.Side.Itself -> it.id == caster
        }
    }.filter { spell.creatureTypes.isEmpty() || it.creatureType(rulebook) in spell.creatureTypes }

/**
 * Whether [caster]'s [spell], a ward of a base Armor Class cast between fights, already wards everyone of the party it
 * could: someone it reaches wears no armour, and each who wears none has it. The sheet says so of the cast it greys.
 */
fun DndState.alreadyWardedBy(caster: ActorId, spell: Spell, rulebook: Rulebook): Boolean {
    val given = (spell.resolves as? Automatic.Gives)?.takeIf { spell.castsBetweenFights && it.gift is Automatic.Ward.BaseArmorClass }
        ?: return false
    val unarmoured = reachedBy(caster, spell, given.side, partyMembers(), rulebook).filter { it.armourWorn(rulebook).isEmpty() }
    return unarmoured.isNotEmpty() && unarmoured.all { member -> member.effects.any { it.source == ActiveEffect.Source.ofSpell(spell.id) } }
}

// shortcut: Guidance is not cast between fights, so it helps no check of a scene; offer it once spells are cast before a
// scene's checks (D43).

// shortcut: a spell that gives light (Light, #363) is not cast between fights, though its light lasts past one; offer it once a
// scene between fights reads light.

/**
 * Whether [this] spell does something between fights for someone of the party: it heals, or it wards with a base Armor
 * Class lasting an hour or more. What a spell gives only for a fight does nothing then: a ward until the caster's next
 * turn or held with Concentration, bonuses, Toughness until the fight ends, a cure of conditions that end with it, a
 * mark, a favor or a revival within the fight's rounds; nor does an attack, a save or darts at foes.
 */
val Spell.castsBetweenFights: Boolean
    get() {
        val given = resolves as? Automatic.Gives ?: return false
        return given.side != Spell.Side.Foes && when (val gift = given.gift) {
            is Automatic.Healing -> true
            is Automatic.Ward.BaseArmorClass -> gift.minutes >= MINUTES_AN_HOUR
            is Automatic.Ward.RaisedArmorClass, is Automatic.Ward.HeldArmorClass, is Automatic.Bonuses, is Automatic.Guidance, is Automatic.Toughness,
            is Automatic.Cure, is Automatic.Mark, is Automatic.Favor, is Automatic.Revival, is Automatic.Glows, Automatic.Stabilize,
            -> false
        }
    }

/**
 * Whether [gift] would help [target] between fights, the spell doing something then ([castsBetweenFights]): healing
 * one who is hurt and can regain Hit Points, or warding one wearing no armour and not warded by [spell] yet.
 */
private fun helps(target: Actor, spell: Spell, gift: Automatic.Gift, rulebook: Rulebook): Boolean = when (gift) {
    is Automatic.Healing -> !target.cannotHeal && target.hp < target.maxHp(rulebook)
    is Automatic.Ward.BaseArmorClass -> target.armourWorn(rulebook).isEmpty() &&
        target.effects.none { it.source == ActiveEffect.Source.ofSpell(spell.id) }
    is Automatic.Ward.RaisedArmorClass, is Automatic.Ward.HeldArmorClass, is Automatic.Bonuses, is Automatic.Guidance, is Automatic.Toughness,
    is Automatic.Cure, is Automatic.Mark, is Automatic.Favor, is Automatic.Revival, is Automatic.Glows, Automatic.Stabilize,
    -> false
}

/**
 * [cast] as the player answers it between a scene's choices, which must still be offered: on the one member it helps,
 * on each it strikes, the most hurt first, when it strikes several, or else the player is asked on whom ([CastOn]).
 */
internal fun DndState.castBetween(cast: DndEffect.CastBetween, rulebook: Rulebook, dice: Dice): Stepped {
    val offered = castsBetweenFights(rulebook).find { it.caster == cast.caster && it.spell.id == cast.spell && it.ritual == cast.ritual }
        ?: throw Refusal("${cast.caster.value} can't cast ${cast.spell} now")
    val count = offered.spell.targetsAbove(0).count
    if (offered.targets.size == 1 || count > 1) {
        val struck = offered.targets.sortedBy { actors.getValue(it).hp }.take(count)
        return castOn(offered, struck, rulebook, dice)
    }
    val asked = CastOn(cast.caster, cast.spell, cast.ritual, offered.targets)
    val decision = Decision(
        "dnd5.5e:castOn:${cast.caster.value}:${cast.spell.content}${if (cast.ritual) ":ritual" else ""}",
        ActorId.PLAYER,
        "Cast it on whom?",
        asked.options,
        asked,
    )
    return SystemResult(next = listOf(Next.Ask(decision)))
}

/** [frame]'s spell cast on the member the player chose, which it must still help. */
internal fun DndState.castBetween(frame: DndFrame.CastBetween, rulebook: Rulebook, dice: Dice): Stepped {
    val offered = castsBetweenFights(rulebook).find { it.caster == frame.caster && it.spell.id == frame.spell && it.ritual == frame.ritual }
        ?.takeIf { frame.target in it.targets } ?: throw Refusal("${frame.caster.value} can't cast ${frame.spell} on ${frame.target.value} now")
    return castOn(offered, listOf(frame.target), rulebook, dice)
}

// The spell cast as in a fight, on those it strikes, but with nothing of a turn spent.
private fun DndState.castOn(offered: CastBetweenFights, struck: List<ActorId>, rulebook: Rulebook, dice: Dice): Stepped =
    cast(offered.caster, offered.spell.id, null, rulebook, dice, ritual = offered.ritual) { struck.map(DndFrame.Dart.Aimed::At) }

private const val CAST = "cast:"
private const val RITUAL = "ritual:"
