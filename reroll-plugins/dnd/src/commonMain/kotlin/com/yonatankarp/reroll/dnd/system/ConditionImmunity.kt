package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * Whether [this] creature is immune to [condition], so nothing gives it the condition: a monster, or a character in a
 * form, whose stat block prints the immunity. A character in no form is immune to none.
 */
internal fun Actor.immuneTo(condition: Condition, rulebook: Rulebook): Boolean =
    !playsItsCharacter && statBlock(rulebook).immuneTo(condition)

/**
 * The conditions of [afflicts] [this] creature is given, in their order: each but one it is immune to, or immune to the
 * condition that one is given with or ends with.
 */
internal fun Actor.givenOf(afflicts: Spell.Resolution.Save.OnFail.Afflicts, rulebook: Rulebook): List<Condition> =
    afflicts.conditions.filterNot { condition ->
        immuneTo(condition, rulebook) ||
            listOfNotNull(afflicts.immuneWith[condition], afflicts.endsWith[condition]).any { immuneTo(it, rulebook) }
    }

/**
 * Whether [this] creature succeeds on its save against [afflicts] without a roll: it is of a creature type the
 * affliction spares, a character of a people it spares, or a monster immune to Exhaustion where it spares those.
 */
internal fun Actor.sparedBy(afflicts: Spell.Resolution.Save.OnFail.Afflicts, rulebook: Rulebook): Boolean =
    creatureType(rulebook) in afflicts.sparedTypes || build?.species?.id?.name in afflicts.sparedPeoples ||
        // shortcut: a character is immune to Exhaustion by nothing the rules play, upgrade when a species or feature gives it.
        afflicts.sparesExhaustionImmune && !playsItsCharacter && statBlock(rulebook).immuneToExhaustion

/**
 * The creature type [this] creature is: its character's species', or its stat block's, its own where a form it has taken keeps
 * it, null where that prints none.
 */
internal fun Actor.creatureType(rulebook: Rulebook): CreatureType? =
    build?.species?.creatureType ?: (if (form?.keeps?.contains(Kept.Type) != false) ownStatBlock(rulebook) else statBlock(rulebook)).creatureType
