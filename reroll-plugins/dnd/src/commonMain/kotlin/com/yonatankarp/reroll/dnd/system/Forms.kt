package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Polymorphs
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemResult

// A creature in another creature's form: the forms a spell offers, the form taken, and the forms that end.

/** The form [this] creature has taken, if any: a creature has one at a time. */
internal val Actor.form: Modifier.Form? get() = effects.firstNotNullOfOrNull { it.modifier as? Modifier.Form }

/**
 * What [this] creature spends of its stat block's [pool]: the pool itself in its own stat block, and in a form, the
 * form's own, kept apart from its bearer's as `form:<the form's stat block>:<pool>`, so what the form spends is never
 * its bearer's. The key is built here alone and never taken apart, as a stat block's id holds a colon itself; a Long
 * Rest knows a form's by its start alone ([Actor.Resource.Pool.ofAForm]).
 */
internal fun Actor.poolOf(pool: String): Actor.Resource =
    Actor.Resource.of(form?.let { "${Actor.Resource.FORM}${it.monster}:$pool" } ?: pool)

/** The stat block [this] monster plays by: its form's, or else its own; null for a character. */
internal val Actor.statBlockId: Monster.Id? get() = monster?.let { form?.monster ?: it }

/**
 * The forms [polymorphs] lets its caster give [target]: every stat block played whole ([Monster.wholly]) of one of its
 * types, or of any where it names none, whose challenge rating is no higher than the target's own, the lowest rating
 * first, then the fewest Hit Points, then by id; none for a creature whose own stat block prints no rating, or for a
 * character.
 */
// shortcut: a character, who has a level and no challenge rating, is never offered a form (polymorph-foes-only); upgrade
// with D38a2's character routing.
internal fun Rulebook.formsFor(target: Actor, polymorphs: Polymorphs): List<Monster.Id> {
    if (target.build != null) return emptyList()
    val most = target.ownStatBlock(this).challenge?.rating ?: return emptyList()
    return statBlocks.entries
        .filter { (_, it) -> it.wholly && (polymorphs.types.isEmpty() || it.creatureType in polymorphs.types) }
        .filter { (_, it) -> (it.challenge?.rating ?: return@filter false) <= most }
        .sortedWith(compareBy({ (_, it) -> it.challenge?.rating }, { (_, it) -> it.stats().maxHp }, { (id, _) -> id.toString() }))
        .map { it.key }
}

/**
 * Whether [this] creature is one [spell] can strike: any creature, for a spell that gives no form; for one that does, a
 * monster in no form already, holding no Temporary Hit Points, with a form to take ([formsFor]).
 */
// shortcut: polymorph-own-temp-hp: a target already holding Temporary Hit Points keeps the spell told (weaker), as the
// save keeps one count of them with no source; upgrade when Temporary Hit Points keep their source (#309 D38 R1).
internal fun Actor.takesAFormOf(spell: Spell, rulebook: Rulebook): Boolean {
    val polymorphs = (spell.resolves as? Spell.Resolution.Save)?.onFail as? Polymorphs ?: return true
    return form == null && tempHp == 0 && rulebook.formsFor(this, polymorphs).isNotEmpty()
}

/** [chooser]'s choice of the form what [source] does gives [target], which failed its save: "Which form?". */
internal fun formToChoose(chooser: ActorId, source: ActiveEffect.Source, target: ActorId, forms: List<Monster.Id>): Decision<DndFrame, DndResume> {
    val choice = ChooseForm(chooser, source, target, forms)
    return Decision("dnd5.5e:form:${target.value}", chooser, "Which form?", choice.options, choice)
}

/**
 * What [frame]'s form leaves on its target: the form of the stat block picked, keeping what the chooser's spell keeps,
 * Temporary Hit Points of the form's Hit Points, then the form of the stat block picked, keeping what the chooser's
 * spell keeps, while the chooser keeps Concentration on it, at most the spell's minutes, ending once the target has no
 * Temporary Hit Points left where the spell says so, which vanish as it ends. A form the content holds no
 * stat block for, a source that is no spell of the chooser's giving a form, or a form the spell does not offer its
 * target ([formsFor]) is refused.
 */
internal fun DndState.formTaken(frame: DndFrame.TakeForm, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val statBlock = rulebook.monster(frame.form) ?: throw Refusal("No stat block for the form ${frame.form}")
    val chooser = actors.getValue(frame.chooser)
    val spell = (frame.source.origin as? ActiveEffect.Source.Origin.Entry)?.id?.let { chooser.spellOf(KnownAction.Id.Cast(Spell.Id(it))) }
    val polymorphs = (spell?.resolves as? Spell.Resolution.Save)?.onFail as? Polymorphs
        ?: throw Refusal("${frame.source} gives ${frame.chooser.value} no form to pick")
    // A form picked is one the spell offers its target, so a save never names a stronger one.
    if (frame.form !in rulebook.formsFor(actors.getValue(frame.target), polymorphs)) {
        throw Refusal("${frame.form} is no form ${frame.source} gives ${frame.target.value}")
    }
    val form = Modifier.Form(frame.form, polymorphs.keeps, untilNoTempHp = polymorphs.untilNoTempHp, tempHpVanish = true)
    val effect = ActiveEffect(
        frame.source, frame.chooser, ActiveEffect.What.Changes(form), ActiveEffect.Lasts.WhileConcentrating, runsOutAfter(chooser, spell),
    )
    // The Temporary Hit Points come first, so the form never lands on a creature with none left.
    return listOf(DndEvent.TempHpGained(frame.target, statBlock.stats().maxHp), DndEvent.EffectAdded(frame.target, effect))
        .map { Occurrence.Own(it) }
}

/**
 * [result] with every form that must end ended after each of its own events, as it lands: a form or a shape on a dead creature,
 * one that ends [Modifier.Form.untilIncapacitated] on an Incapacitated creature, and one that ends
 * [Modifier.Form.untilNoTempHp] on a creature with none left.
 */
internal fun DndState.formsSettled(result: Stepped): Stepped {
    val given = result.events.any { ((it as? Occurrence.Own)?.event as? DndEvent.EffectAdded)?.effect?.modifier.changesItsStatBlock == true }
    if (actors.values.none { it.form != null || it.shape != null } && !given) return result
    var state = this
    val events = result.events.flatMap { occurrence ->
        val event = (occurrence as? Occurrence.Own)?.event ?: return@flatMap listOf(occurrence)
        state = state.apply(event)
        val ended = state.formsEnding()
        ended.forEach { state = state.apply(it) }
        listOf(occurrence) + ended.map { Occurrence.Own(it) }
    }
    return if (events.size == result.events.size) result else SystemResult(events, result.next)
}

/** Whether [this] modifier puts its creature in another stat block's form or in another shape of its own. */
private val Modifier?.changesItsStatBlock: Boolean get() = this is Modifier.Form || this is Modifier.Shape

/** Each form in [this] state that must end now, as [formsSettled] says, ended, and each shape of a dead creature. */
private fun DndState.formsEnding(): List<DndEvent> = shapesEnding() + actors.values.mapNotNull { actor ->
    val effect = actor.effects.firstOrNull { it.modifier is Modifier.Form } ?: return@mapNotNull null
    val form = effect.modifier as? Modifier.Form ?: return@mapNotNull null
    val ends = actor.isDead || (form.untilIncapacitated && actor.isIncapacitated) || (form.untilNoTempHp && actor.tempHp == 0)
    DndEvent.EffectEnded(actor.id, effect.source, effect.caster).takeIf { ends }
}

/** The shape of each dead creature in [this] state, ended: a creature dies in its true shape. */
private fun DndState.shapesEnding(): List<DndEvent> = actors.values.filter { it.isDead }.mapNotNull { actor ->
    actor.effects.firstOrNull { it.modifier is Modifier.Shape }?.let { DndEvent.EffectEnded(actor.id, it.source, it.caster) }
}
