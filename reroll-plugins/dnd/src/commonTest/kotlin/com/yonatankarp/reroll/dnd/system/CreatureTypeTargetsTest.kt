package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell that strikes only creatures of some types, as Hold Person's Humanoid, made up at level 1 so the wizard pregen
// at level 1 knows it: a foe within 90 feet makes a Wisdom save or is Paralyzed. It is offered, and its targets chosen,
// only among the humanoids: a guard captain is one, a goblin warrior (Fey) and a stat block of no type are not. The
// wizard on 5,5, the foes on row 1.

private val A_HUMANOID_HOLD = Spell(
    spellId("made-up-humanoid-hold"), Spell.Level.of(1), 90,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Paralyzed)), moreTargets = 1),
    concentration = 1,
    creatureTypes = setOf(CreatureType.Humanoid),
)

private const val THE_HOLD = "spell:srd52:spell/made-up-humanoid-hold"

private val CAPTAIN = ActorId("captain")

private val UNTYPED = ActorId("untyped")

private val CAPTAIN_2 = ActorId("captain-2")

/** The wizard knowing the hold, on its turn, before a goblin, a guard captain, a goblin of no type and another captain. */
private fun theHolderFacingAll(): DndState = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_HUMANOID_HOLD)).built()) to Square(5, 5),
    aGoblin() to Square(3, 1), aGoblin(CAPTAIN, statBlock = GUARD_CAPTAIN) to Square(5, 1),
    aGoblin(UNTYPED, statBlock = testMonster("untyped")) to Square(7, 1), aGoblin(CAPTAIN_2, statBlock = GUARD_CAPTAIN) to Square(9, 1),
).atTurnOf(ActorId.PLAYER)

class CreatureTypeTargetsTest {
    @Test
    fun `the hold is offered only at the humanoid foes`() {
        // Given
        val expected = listOf("$THE_HOLD|captain", "$THE_HOLD|captain-2")

        // When
        val actual = requireNotNull(ARENA_RULES.nextDecision(theHolderFacingAll())).options.map { it.id.value }
            .filter { it.startsWith(THE_HOLD) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast from a higher slot its two targets are chosen among the humanoid foes alone`() {
        // Given
        val fight = theHolderFacingAll()
        val candidates = listOf(PickTargets.Candidate(CAPTAIN, 10), PickTargets.Candidate(CAPTAIN_2, 10))
        val expected = Played(emptyList(), fight, PickTargets(ActorId.PLAYER, Picking.OfSpell(A_HUMANOID_HOLD.id, Spell.Level.of(2)), candidates, 2, false, emptyList()))

        // When
        val actual = fight.played(castingSpell(A_HUMANOID_HOLD.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(2)), 2))

        // Then
        assertEquals(expected, actual)
    }
}
