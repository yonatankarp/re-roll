package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A charm as Charm Person lays it, ended only by damage its caster or one on its caster's side deals. The player charmed
// the goblin; its friend stands with it, and a second goblin with the charmed one.

private val PLAYER = ActorId.PLAYER

/** Charmed by [caster], until its side hurts the charmed creature. */
private fun charmedBy(caster: ActorId) = ActiveEffect(
    ActiveEffect.Source.of("spell:test:spell/a-charm"), caster, ActiveEffect.What.Has(Condition.Charmed), ActiveEffect.Lasts.UntilEnded,
    endsOnCasterSideDamage = true,
)

private fun theCharmedGoblin(charm: ActiveEffect = charmedBy(PLAYER)): DndState =
    aFight(fighter(PLAYER), fighter(ALLY), aGoblin(effects = listOf(charm)), aGoblin(GOBLIN_2))

/** What ends on the goblin as it takes 1 damage dealt by [by], or by no creature when null. */
private fun DndState.endedBy(by: ActorId?): List<DndEvent> =
    dealt(GOBLIN, by, mapOf(DamageType.Piercing to 1), false, SRD_RULEBOOK, noDice()).owned().filterIsInstance<DndEvent.EffectRanOut>()

private val THE_CHARM_ENDS = listOf(DndEvent.EffectRanOut(GOBLIN, charmedBy(PLAYER)))

private fun List<Occurrence<DndEvent>>.ended(): List<DndEvent> = owned().filterIsInstance<DndEvent.EffectRanOut>()

/** The player's [player] on 5,5 and the goblin it charmed on 5,4, which bears [also] besides. */
private fun theCharmerBeside(player: Actor, vararg also: ActiveEffect): DndState =
    anArena(player to Square(5, 5), aGoblin(effects = listOf(charmedBy(PLAYER)) + also) to Square(5, 4))

class EndsOnCasterSideDamageTest {
    @Test
    fun `its caster's damage ends the charm, and so does the caster's friend's`() {
        // Given
        val expected = listOf(THE_CHARM_ENDS, THE_CHARM_ENDS)

        // When
        val actual = listOf(PLAYER, ALLY).map { theCharmedGoblin().endedBy(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage from the goblin's own side, from itself or from no creature leaves the charm`() {
        // Given
        val expected = listOf(emptyList(), emptyList(), emptyList<DndEvent>())

        // When
        val actual = listOf(GOBLIN_2, GOBLIN, null).map { theCharmedGoblin().endedBy(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any creature's damage ends a charm whose caster is gone`() {
        // Given
        val orphaned = charmedBy(ActorId("gone"))
        val expected = listOf<DndEvent>(DndEvent.EffectRanOut(GOBLIN, orphaned))

        // When
        val actual = theCharmedGoblin(orphaned).endedBy(GOBLIN_2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its caster's sword ends it, hitting or only grazing`() {
        // Given
        val fight = aFighterWithA("greatsword", aGoblin(effects = listOf(charmedBy(PLAYER))))
        val swing = swinging("greatsword")
        val expected = listOf(THE_CHARM_ENDS, THE_CHARM_ENDS)

        // When
        val actual = listOf(
            fight.hit(PLAYER, swing, GOBLIN, false, Edge.None, false, null, null, MASTERY_RULEBOOK, ScriptedDice(listOf(3, 3, 3, 3))).events.ended(),
            fight.masteryOfTheMiss(swing).first.ended(),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its caster's spells end it, whether a dart, a save's damage, half an arrow's acid or the acid it leaves`() {
        // Given
        val fight = theCharmerBeside(aWizard(3), acidFrom())
        val wizard = fight.actors.getValue(PLAYER)
        val dart = DndFrame.Dart(PLAYER, MAGIC_MISSILE_ID, DndFrame.Dart.Aimed.At(GOBLIN))
        val acid = mapOf(DamageType.Acid to 2)
        val expected = listOf(THE_CHARM_ENDS, THE_CHARM_ENDS, THE_CHARM_ENDS, THE_CHARM_ENDS)

        // When
        val actual = listOf(
            fight.dartStruck(dart, ARENA_RULEBOOK, ScriptedDice(listOf(1))),
            fight.savedAgainst(
                wizard, Ability.Constitution, acid, SavedDamage.None, GOBLIN, ARENA_RULEBOOK, ScriptedDice(listOf(1)), dc = Dc.of(13),
            ).events,
            fight.missDealt(PLAYER, CAST_ACID_ARROW, GOBLIN, null, null, ARENA_RULEBOOK, ScriptedDice(listOf(1, 1, 1, 1))),
            fight.turnEndDamaged(DndFrame.TurnEndDamage(GOBLIN, ACID_BURNING), ARENA_RULEBOOK, ScriptedDice(listOf(1, 1))),
        ).map { it.ended() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate its caster bursts beside the goblin ends it`() {
        // Given
        val fight = theCharmerBeside(thePlayer(SRD_FIGHTER))
        val burst = MapObject.Burst(5, Ability.Dexterity, Dc.of(15), DiceExpression(1, Die.D6), DamageType.Lightning, half = true)
        val crate = MapObject(THE_CRATE, setOf(Square(5, 3)), 15, 5, emptySet(), emptySet(), emptySet(), null, false, burst)
        val expected = THE_CHARM_ENDS

        // When
        val actual = fight.burstOf(crate, PLAYER, ARENA_RULEBOOK, ScriptedDice(listOf(6, 1))).ended()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster's bolt ends the charm it laid on the player`() {
        // Given
        val charm = charmedBy(GOBLIN)
        val fight = anArena(aGoblin(hp = 30, statBlock = A_MENDER) to Square(5, 1), thePlayer(SRD_FIGHTER).copy(effects = listOf(charm)) to Square(5, 5))
        val expected = listOf<DndEvent>(DndEvent.EffectRanOut(PLAYER, charm))

        // When
        val actual = fight.sureDone(DndFrame.SureDone(GOBLIN, KnownAction.Id.Printed(1), PLAYER), ARENA_RULEBOOK, ScriptedDice(listOf(1, 1, 1))).ended()

        // Then
        assertEquals(expected, actual)
    }
}
