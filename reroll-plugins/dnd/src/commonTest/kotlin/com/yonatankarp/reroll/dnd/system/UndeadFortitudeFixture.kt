package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

// The SRD zombie (Constitution 16, so +3 to its Constitution saves; Wisdom 6 and proficient in Wisdom saves, so +0;
// immune to Poison damage) on 5,4 beside the fighter (longsword +5, 1d8 + 3 Slashing, its first damage rolled twice by
// Savage Attacker) on 5,5, and what the zombie's Undead Fortitude tells.

val ZOMBIE = ActorId("zombie")

/**
 * A creature of [statBlock] as [id] on [side] at [hp] and [tempHp], with [effects] on it: a monster, on the party's
 * side too, never a character.
 */
fun aStatBlockCreature(
    id: ActorId,
    statBlock: ContentId,
    side: Actor.Side = Actor.Side.Enemy,
    hp: Int,
    tempHp: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
): Actor = Actor(
    id, side, hp, tempHp, Actor.DeathSaves(0, 0), effects, Actor.Exhaustion.of(0), Actor.Budget.Whole, emptyList(),
    Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build = null, heroicInspiration = false,
    monster = Monster.Id(statBlock),
)

/** The zombie at [hp] and [tempHp] on [side], with [effects] on it. */
fun aZombie(hp: Int = 4, tempHp: Int = 0, side: Actor.Side = Actor.Side.Enemy, effects: List<ActiveEffect> = emptyList()) =
    aStatBlockCreature(ZOMBIE, SRD_ZOMBIE, side, hp, tempHp, effects)

/** The fighter on 5,5, whose turn it is, beside [zombie] on 5,4. */
fun theFighterBesideTheZombie(zombie: Actor = aZombie()): DndState =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), zombie to Square(5, 4))

/** [amount] of [type] hurting the zombie, from a [critical] hit or not, with [held] more held off by Undead Fortitude. */
fun theZombieHurt(amount: Int, type: DamageType, critical: Boolean = false, held: Int = 0): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(ZOMBIE, amount, critical, massive = false, type = type, held = held))

/** The zombie's Constitution save of Undead Fortitude against [dc], rolled [natural] for a [total]. */
fun theZombieHoldingOn(natural: Int, total: Int, dc: Int): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.RollReported(ZOMBIE, face(natural), total, DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(dc))),
)

/** The zombie's save with Advantage against the wizard's Hideous Laughter, [natural] beside [setAside], and its fit ending. */
fun theZombieLaughingItOff(natural: Int, setAside: Int): List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(aSave(ZOMBIE, Ability.Wisdom, 13, natural, natural, setAside = setAside)),
    Occurrence.Own(DndEvent.EffectEnded(ZOMBIE, LAUGHING, ActorId.PLAYER)),
)

val THE_ZOMBIE_DEFEATED: Occurrence<DndEvent> = Occurrence.Told(NarrativeEvent.ActorDefeated(ZOMBIE))

/** What a test of Undead Fortitude reads of [events]: the rolls, the damage, the effects ended and what is told. */
fun fortitudeOf(events: List<Occurrence<DndEvent>>): List<Occurrence<DndEvent>> = events.filter { occurrence ->
    when (occurrence) {
        is Occurrence.Told -> true
        is Occurrence.Own -> occurrence.event.let { it is DndEvent.RollReported || it is DndEvent.Damaged || it is DndEvent.EffectEnded }
    }
}
