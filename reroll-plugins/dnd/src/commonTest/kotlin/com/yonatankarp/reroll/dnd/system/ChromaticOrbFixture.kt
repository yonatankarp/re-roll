package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.CHROMATIC_ORB
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence

// Chromatic Orb in the wizard pregen's hands, as its only levelled spell: a ranged spell attack at +5 against a goblin
// warrior's Armor Class 15, 3d8 on a hit, 1d8 more for each higher slot. The wizard stands on 5,5.

/** The orb's action. */
val THE_ORB: KnownAction.Id = KnownAction.Id.Cast(CHROMATIC_ORB.id)

/** The wizard pregen as the player at [level], knowing Chromatic Orb, with Heroic Inspiration when [inspired]. */
fun anOrbWizard(level: Int = 1, inspired: Boolean = false): Actor =
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(level, levelled = listOf(CHROMATIC_ORB)).built(), heroicInspiration = inspired)

/** The orb wizard on 5,5 taking its turn first, among [others]. */
fun theOrbWizardAmong(vararg others: Pair<Actor, Square>, wizard: Actor = anOrbWizard()) = anArena(wizard to Square(5, 5), *others)

/** The player casting Chromatic Orb at [target], unhurt, with a higher [slot] when one is named. */
fun castingTheOrbAt(target: ActorId, slot: Int? = null): DndFrame =
    casting(TurnChoice.Use(THE_ORB, target, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt), slot?.let(Spell.Level::of)))

/** The orb's attack roll at [target]: [natural] on the d20, 5 more for the total, against Armor Class 15. */
fun orbRolled(target: ActorId, natural: Int, critical: Boolean = false): Occurrence<DndEvent> = reported(
    ActorId.PLAYER, THE_ORB, natural, natural + 5, target, 15,
    if (natural + 5 >= 15 || critical) AttackOutcome.Hit(critical) else AttackOutcome.Miss,
)

/** [target] taking [amount] of [type] from the orb. */
fun orbDamaged(target: ActorId, amount: Int, critical: Boolean = false, type: DamageType = DamageType.Acid): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(target, amount, critical = critical, massive = false, type = type))

/** The orb's type and leap answered as the policy answers them, and nothing else. */
val BY_POLICY: (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = { asked, state ->
    if (asked.resume is ChooseOrbType || asked.resume is ChooseLeap) ARENA_RULES.policy(asked, state, noDice()) else null
}

/**
 * The attack rolls and damage of the player casting [cast] on dice showing [faces], in the order they came, its type and
 * leaps picked by [answering], by default as the policy picks them.
 */
fun DndState.orbed(
    cast: DndFrame,
    vararg faces: Int,
    answering: (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = BY_POLICY,
): List<Occurrence<DndEvent>> =
    played(cast, *faces, answering = answering).events.filter {
        it is Occurrence.Own && (it.event is DndEvent.RollReported || it.event is DndEvent.Damaged)
    }
