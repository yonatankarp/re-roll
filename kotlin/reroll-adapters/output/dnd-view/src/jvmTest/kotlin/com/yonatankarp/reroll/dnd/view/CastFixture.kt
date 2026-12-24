package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.spellcasting.A_WARDING_RITUAL
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.kernel.actor.ActorId

/** [this] character as [id], at [hp], having spent [spent], playing [build]. */
private fun Actor.asMember(id: ActorId, hp: Int = this.hp, spent: Actor.Spent = this.spent, build: CharacterBuild? = this.build) = Actor(
    id, side, hp, tempHp, deathSaves, effects, exhaustion, budget, usedThisTurn, spent, inventory, build, heroicInspiration,
    monster, concentratingOn, pregen,
)

/** Hollis hurt to 3 Hit Points between fights, with the cleric pregen at [hp] beside it as the companion [ALLY]. */
fun hollisHurtWithAClericCompanion(hp: Int? = null): DndState {
    val cleric = aRunAs(SRD_CLERIC).player
    return DndState(listOf(HOLLIS_CHOSEN.player.asMember(ActorId.PLAYER, hp = 3), cleric.asMember(ALLY, hp = hp ?: cleric.hp)))
}

/** Hollis between fights with the cleric pregen beside it as the companion [ALLY], everyone unhurt. */
fun hollisWithAClericCompanion(): DndState = DndState(listOf(HOLLIS_CHOSEN.player, aRunAs(SRD_CLERIC).player.asMember(ALLY)))

/** The wizard pregen at level 1 between fights, knowing [A_WARDING_RITUAL] beside its spells, both its level 1 slots spent. */
fun aWizardKnowingTheRitualWithNoSlotLeft(): DndState {
    val wizard = aRunAs(SRD_WIZARD).player
    val spent = Actor.Spent(mapOf(Actor.Resource.SpellSlot(1) to 2))
    return DndState(listOf(wizard.asMember(ActorId.PLAYER, spent = spent, build = wizardPregen(1, WIZARD_LEVELLED + A_WARDING_RITUAL).built())))
}

/** The wizard pregen at level 1 between fights, with [friend] beside it as the companion [ALLY]. */
fun aWizardBeside(friend: Actor): DndState = DndState(listOf(aRunAs(SRD_WIZARD).player, friend.asMember(ALLY)))
