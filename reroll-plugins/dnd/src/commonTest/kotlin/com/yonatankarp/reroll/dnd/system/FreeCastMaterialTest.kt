package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Nature
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.FAVORED_ENEMY_RANGER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell cast free of a slot, as Favored Enemy casts Hunter's Mark, needs its costly components as a slotted cast does:
// a Hunter's Mark given components of 10 GP, all consumed, beside the goblins.

private val PRICED_MARK = HUNTERS_MARK.let {
    Spell(it.id, it.level, it.range, it.resolves, it.castingTime, it.concentration, it.creatureTypes, it.seen, Spell.Material(Coins.of(1_000), Coins.of(1_000)))
}

/** The Favored Enemy ranger knowing the priced Hunter's Mark beside the goblins, the party holding [gold]. */
private fun theRangerWithAPricedMark(gold: Coins): DndState {
    val build = buildOf(
        abilityScores(8, 15, 13, 10, 14, 12), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
        listOf(level(FAVORED_ENEMY_RANGER, skills(Athletics, Investigation, Nature), weaponMastery("rapier", "heavy-crossbow"), spells(PRICED_MARK))),
        species = ORC,
    ).built()
    val fight = theFavoredRangerBesideTheGoblins(ranger = aFavoredRanger().copy(build = build))
    return DndState(fight.actors.values.toList(), gold, fight.difficulty, fight.combat)
}

class FreeCastMaterialTest {
    @Test
    fun `a free cast is not offered a copper short of the components' worth`() {
        // Given
        val fight = theRangerWithAPricedMark(Coins.of(999))

        // When
        val actual = fight.huntersMarksOffered().filter { ":free" in it }

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a free cast is offered once the party holds the components' worth`() {
        // Given
        val fight = theRangerWithAPricedMark(Coins.of(1_000))

        // When
        val actual = fight.huntersMarksOffered().count { ":free" in it }

        // Then
        assertEquals(2, actual)
    }

    @Test
    fun `a free cast pays what it consumes once`() {
        // Given
        val fight = theRangerWithAPricedMark(Coins.of(1_000))
        val free = TurnChoice.Cast(HUNTERS_MARK.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10)), free = true)

        // When
        val actual = fight.played(DndFrame.TakeAction(ActorId.PLAYER, free), rules = FAVORED_RANGER_RULES).events
            .filter { (it as? Occurrence.Own)?.event is DndEvent.GoldSpent }

        // Then
        assertEquals(listOf<Occurrence<DndEvent>>(Occurrence.Own(DndEvent.GoldSpent(Coins.of(1_000)))), actual)
    }
}
