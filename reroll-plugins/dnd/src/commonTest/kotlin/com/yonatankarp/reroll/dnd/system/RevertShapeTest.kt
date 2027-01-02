package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A made-up cantrip of 60 feet, a Constitution save against the cleric pregen's DC 13 or 1d6 Radiant, whose failure
// also returns its creature to its true form: the d6 rolled first, then the save. The cleric on 5,5; 20 feet north on
// 5,1 the changer in its bear shape (ChangerFixture), or a goblin in the changer's form, the player's own spell's,
// with 3 Temporary Hit Points left.

private val REVEALING_BEAM = Spell(
    spellId("revealing-beam"), Spell.Level.of(0), 60,
    Spell.Resolution.Save(
        Ability.Constitution,
        Spell.Resolution.Save.OnFail.Damages(
            DiceExpression.of("1d6"), DamageType.Radiant, null, Spell.Resolution.Save.OnFail.Damages.Rider.RevertsShape,
        ),
    ),
)

private val CHANGER = ActorId("changer")

private val IN_BEAR_SHAPE =
    ActiveEffect(ActiveEffect.Source.ofPrinted(2), CHANGER, ActiveEffect.What.Changes(Modifier.Shape("bear")), ActiveEffect.Lasts.UntilEnded)

private val IN_THE_CHANGERS_FORM = ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/polymorph"), ActorId.PLAYER,
    ActiveEffect.What.Changes(Modifier.Form(Monster.Id(A_CHANGER), setOf(Kept.Type), untilNoTempHp = true, tempHpVanish = true)),
    ActiveEffect.Lasts.WhileConcentrating,
)

private fun theBeamingCleric(): Actor = thePlayer(SRD_CLERIC).copy(build = clericPregen(1, cantrips = listOf(SACRED_FLAME, REVEALING_BEAM)).built())

private fun theClericFacing(target: Actor): DndState = anArena(theBeamingCleric() to Square(5, 5), target to Square(5, 1))

private fun DndState.beaming(target: ActorId, vararg faces: Int): List<DndEvent> =
    played(castingAt(REVEALING_BEAM.id, target), *faces).events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

class RevertShapeTest {
    @Test
    fun `a changer in its bear shape failing its save takes the d6 and returns to its true shape`() {
        // Given
        val fight = theClericFacing(fighter(CHANGER, Actor.Side.Enemy, hp = 30, statBlock = A_CHANGER, effects = listOf(IN_BEAR_SHAPE)))
        val expected = listOf(DndEvent.Damaged(CHANGER, 4, false, false, DamageType.Radiant), DndEvent.EffectEnded(CHANGER, IN_BEAR_SHAPE.source, CHANGER))

        // When
        val actual = fight.beaming(CHANGER, 4, 2).takeLast(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a form failing its save takes the d6 and its form ends, its temporary hit points with it`() {
        // Given
        val fight = theClericFacing(aGoblin(effects = listOf(IN_THE_CHANGERS_FORM)).copy(tempHp = 7))
        val expected = Pair(emptyList<ActiveEffect>(), 0)

        // When
        val actual = fight.played(castingAt(REVEALING_BEAM.id, GOBLIN), 4, 2).state.actors.getValue(GOBLIN).let { it.effects to it.tempHp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone changer in its bear shape failing its save returns to its true shape and is still prone`() {
        // Given
        val prone = given(Condition.Prone, by = ActorId.PLAYER)
        val fight = theClericFacing(fighter(CHANGER, Actor.Side.Enemy, hp = 30, statBlock = A_CHANGER, effects = listOf(IN_BEAR_SHAPE, prone)))
        val expected = listOf(prone)

        // When
        val actual = fight.played(castingAt(REVEALING_BEAM.id, CHANGER), 4, 2).state.actors.getValue(CHANGER).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a changer in its bear shape making its save keeps its shape`() {
        // Given
        val fight = theClericFacing(fighter(CHANGER, Actor.Side.Enemy, hp = 30, statBlock = A_CHANGER, effects = listOf(IN_BEAR_SHAPE)))
        val expected = listOf(IN_BEAR_SHAPE)

        // When
        val actual = fight.played(castingAt(REVEALING_BEAM.id, CHANGER), 4, 19).state.actors.getValue(CHANGER).effects

        // Then
        assertEquals(expected, actual)
    }
}
