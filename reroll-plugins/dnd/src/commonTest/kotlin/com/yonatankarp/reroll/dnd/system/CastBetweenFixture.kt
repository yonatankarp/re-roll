package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.spellcasting.A_WARDING_RITUAL
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

/** What [spell]'s ward leaves on [target] from [caster]: a base Armor Class of 13 plus Dexterity, for 8 hours. */
fun wardOf(spell: Spell, target: ActorId = ActorId.PLAYER, caster: ActorId = ActorId.PLAYER) = DndEvent.EffectAdded(
    target,
    ActiveEffect(
        ActiveEffect.Source.ofSpell(spell.id), caster, ActiveEffect.What.Changes(Modifier.ArmorClassBase(13)),
        ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Lasting(8),
    ),
)

/** The cleric pregen at level 1, hurt to [hp], between fights. */
fun aHurtCleric(hp: Int = 3): DndState = aRunAs(SRD_CLERIC).withPlayerAt(hp)

/** The wizard pregen at level 1 knowing [A_WARDING_RITUAL] beside its spells, having spent [spent], between fights. */
fun aWizardKnowingTheRitual(spent: Actor.Spent = Actor.Spent.Nothing): DndState {
    val run = aRunAs(SRD_WIZARD)
    return run.withPlayerAt(run.player.hp, spent, wizardPregen(1, WIZARD_LEVELLED + A_WARDING_RITUAL).built())
}

/** The cleric pregen at level 1 as the companion [ALLY], at [hp], having spent [spent]. */
fun aLevel1ClericCompanion(hp: Int? = null, spent: Actor.Spent = Actor.Spent.Nothing): Actor =
    aCompanion(pregen = SRD_CLERIC, build = clericPregen(1).built(), hp = hp, spent = withChannelDivinitySpent(1, spent))

/** The run once [events] have happened in it. */
fun DndState.afterAll(vararg events: DndEvent): DndState = after(events.map { Occurrence.Own(it) })

/** The casts the rules offer between this run's choices: each answer's id and whether it needs the scene's time to rest. */
fun DndState.castsOffered(): List<Pair<String, Boolean>> =
    THE_RULES.sceneActions(this).filter { it.effect is DndEffect.CastBetween }.map { it.option.id.value to it.needsRest }

/** The rules' own events among [this] result's. */
fun SystemResult<DndEvent, DndFrame, DndResume>.ownEvents(): List<DndEvent> =
    events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
