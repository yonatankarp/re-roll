package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.Together
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence

// Made-up level 1 spells of 30 feet whose foes are kept together: a chain bolt striking up to three foes, the rest
// within 10 feet of the first, each making a Dexterity save against 2d6 Lightning, half on a success; a snare
// catching up to three foes of the caster's choice inside one 10-foot cube aimed within range, each making a Wisdom
// save or Restrained while its caster concentrates; a fear ring striking up to three foes in range, every two within
// 10 feet of each other, each a Wisdom save or Frightened while its caster concentrates. The wizard at level 1 knows
// one of them alone.

/** The chain bolt: up to three foes, the rest within 10 feet of the first. */
val CHAIN_BOLT = Spell(
    testSpellId("chain-bolt"), Spell.Level.of(1), 30,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("2d6"), DamageType.Lightning, null, halved = true),
        targets = 3,
        together = Together.NearTheFirst(10),
    ),
)

/** The snare: up to three foes inside one 10-foot cube. */
val CUBE_SNARE = Spell(
    testSpellId("cube-snare"), Spell.Level.of(1), 30,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Restrained)),
        targets = 3,
        together = Together.InACube(10),
    ),
    concentration = 1,
)

/** The wide snare: the snare in a 20-foot cube (four squares each way). */
val WIDE_SNARE = Spell(
    testSpellId("wide-snare"), Spell.Level.of(1), 30,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Restrained)),
        targets = 3,
        together = Together.InACube(20),
    ),
    concentration = 1,
)

/** The fear ring: up to three foes within range, every two within 10 feet of each other, each a Wisdom save or Frightened. */
val FEAR_RING = Spell(
    testSpellId("fear-ring"), Spell.Level.of(1), 30,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Frightened)),
        targets = 3,
        together = Together.WithinEachOther(10),
    ),
    concentration = 1,
)

/** The wizard as the player at level 1 knowing [spell] alone of its levelled spells. */
fun aWizardKnowingOnly(spell: Spell): Actor = aWizardOnlyKnowing(spell, 1, 8)

/** Whom [this] fight's player picks for [spell] with the slot it would spend, one by one. */
fun DndState.thePlayersPicks(spell: Spell): List<ActorId> = picksOf(actors.getValue(ActorId.PLAYER), spell.id, null, ARENA_RULEBOOK)

/** The ids of the options asked of the player choosing targets for [spell], having [picked] those. */
fun DndState.pickOptions(spell: Spell, picked: List<ActorId> = emptyList()): List<String> =
    askedBy(choosingTargets(spell.id, picked)).options.map { it.id.value }

/** What the rules make of the player answering [answer] when choosing targets for [spell], having [picked] those. */
fun DndState.answering(spell: Spell, answer: String, picked: List<ActorId>): DndFrame =
    askedBy(choosingTargets(spell.id, picked)).resume.answered(Option.Id(answer))

/** The player casting [spell] at [targets], in that order. */
fun castingAtAll(spell: Spell, targets: List<ActorId>): DndFrame = DndFrame.CastAt(ActorId.PLAYER, spell.id, null, targets)

/** Who takes how much damage from [frame], played on dice showing [faces]. */
fun DndState.damageFrom(frame: DndFrame, vararg faces: Int): List<Pair<ActorId, Int>> =
    played(frame, *faces).events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.Damaged)?.let { hurt -> hurt.actor to hurt.amount } }

/** Who [frame], played on dice showing [faces], leaves with an effect. */
fun DndState.afflictedBy(frame: DndFrame, vararg faces: Int): List<ActorId> =
    played(frame, *faces).events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.EffectAdded)?.actor }
