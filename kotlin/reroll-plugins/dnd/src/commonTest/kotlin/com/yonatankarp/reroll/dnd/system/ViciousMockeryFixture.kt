package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.VICIOUS_MOCKERY
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// Vicious Mockery in the cleric pregen's mouth, beside its Sacred Flame: a Wisdom save against DC 13 (a goblin warrior
// adds -1) or 1d6 Psychic, and the goblin's next attack roll before the end of its own next turn has Disadvantage.

const val VICIOUS_MOCKERY_KEY = "spell:srd52:spell/vicious-mockery"

/** The cleric pregen's build at level 1 knowing Vicious Mockery beside Sacred Flame. */
val A_MOCKING_CLERICS_BUILD = clericPregen(1, cantrips = listOf(SACRED_FLAME, VICIOUS_MOCKERY)).built()

/** The cleric pregen as the player, knowing Vicious Mockery. */
fun aMockingCleric(): Actor = thePlayer(SRD_CLERIC).copy(build = A_MOCKING_CLERICS_BUILD)

/**
 * What a failed save against [caster]'s Vicious Mockery leaves on the goblin: until the end of the goblin's turn in
 * [round], its next one.
 */
fun mockedBy(caster: ActorId, round: Int = 1) = ActiveEffect(
    ActiveEffect.Source.of(VICIOUS_MOCKERY_KEY), caster, ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
    ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(GOBLIN, round, atItsTurnEnd = true),
)
