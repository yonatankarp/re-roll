package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_SICKNESS
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What Ray of Sickness's hit leaves: after its 2d8 Poison, the goblin is Poisoned until the end of the wizard's next
// turn, whatever else poisons it. The wizard knowing it on 5,5, a goblin warrior 20 feet off on 5,1.

private val PLAYER = ActorId.PLAYER

private val CAST_RAY_OF_SICKNESS = KnownAction.Id.Cast(RAY_OF_SICKNESS.id)

private fun aSickeningWizard(): Actor = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, WIZARD_LEVELLED + RAY_OF_SICKNESS).built())

private fun facingTheGoblin(goblin: Actor) = anArena(aSickeningWizard() to Square(5, 5), goblin to Square(5, 1))

private fun DndState.hitByTheRay(vararg faces: Int): List<Occurrence<DndEvent>> {
    val hit = DndFrame.ApplyHit(PLAYER, CAST_RAY_OF_SICKNESS, GOBLIN, critical = false, edge = Edge.None, slot = Spell.Level.of(1))
    return ARENA_RULES.runFrame(hit, this, ScriptedDice(faces.toList())).events
}

private val THE_GOBLIN_POISONED: Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.EffectAdded(
        GOBLIN,
        ActiveEffect(
            ActiveEffect.Source.of("spell:srd52:spell/ray-of-sickness"), PLAYER, ActiveEffect.What.Has(Condition.Poisoned),
            ActiveEffect.Lasts.UntilCastersNextTurnEnds,
        ),
    ),
)

private val SEVEN_POISON: Occurrence<DndEvent> = Occurrence.Own(DndEvent.Damaged(GOBLIN, 7, false, false, DamageType.Poison))

class RayOfSicknessTest {
    @Test
    fun `its hit leaves the goblin poisoned until the end of the wizard's next turn, after the damage`() {
        // Given
        val fight = facingTheGoblin(aGoblin())
        val expected = listOf(SEVEN_POISON, THE_GOBLIN_POISONED)

        // When
        val actual = fight.hitByTheRay(3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the ray drops is still left poisoned, once it is defeated`() {
        // Given
        val fight = facingTheGoblin(aGoblin(hp = 5))
        val expected = listOf(SEVEN_POISON, Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)), THE_GOBLIN_POISONED)

        // When
        val actual = fight.hitByTheRay(3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already poisoned by something else is poisoned by the ray too`() {
        // Given
        val fight = facingTheGoblin(aGoblin(effects = listOf(given(Condition.Poisoned, by = GOBLIN_2))))
        val expected = listOf(SEVEN_POISON, THE_GOBLIN_POISONED)

        // When
        val actual = fight.hitByTheRay(3, 4)

        // Then
        assertEquals(expected, actual)
    }
}
