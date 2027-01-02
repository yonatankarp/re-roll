package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Actor.TurnMark.Companion.REGENERATION_STOPPED
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD troll (94 Hit Points) regains 15 Hit Points at the start of each of its turns; if it takes Acid or Fire
// damage, the trait doesn't function on its next turn. The fighter on 5,5, whose turn it is, and the troll two squares
// north on 5,3, at 50 Hit Points, the two taking turns in that order. The damage is dealt straight to the troll, on no
// dice, and each turn passes on none.

private val TROLL = ActorId("troll")
private val PLAYER = ActorId.PLAYER

private fun aTroll(hp: Int = 50, tempHp: Int = 0, side: Actor.Side = Actor.Side.Enemy, effects: List<ActiveEffect> = emptyList()) =
    aStatBlockCreature(TROLL, SRD_TROLL, side, hp = hp, tempHp = tempHp, effects = effects)

/** The troll bearing the mark of a Sneak Attack made, a mark that is not its Regeneration's. */
private fun aTrollBearingAnotherMark() = aTroll().copy(usedThisTurn = listOf(SNEAK_ATTACK))

private fun theFighterFacing(troll: Actor = aTroll()): DndState =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), troll to Square(5, 3))

/** [amount] damage of [type] dealt to [whom], the troll unless another is named: what happened. */
private fun DndState.hurtingTheTroll(type: DamageType, amount: Int, whom: ActorId = TROLL): List<Occurrence<DndEvent>> =
    dealt(whom, mapOf(type to amount), false, ARENA_RULEBOOK, noDice())

/** The same fight once [amount] damage of [type] is dealt to the troll. */
private fun DndState.afterTheTrollTakes(type: DamageType, amount: Int): DndState = after(hurtingTheTroll(type, amount))

/** The turn of whoever's turn it is ends, on no dice: what happened. */
private fun DndState.theTurnEnds(): List<Occurrence<DndEvent>> =
    ARENA_RULES.runFrame(DndFrame.EndTurn, this, noDice()).events

/** The same fight once the turn of whoever's turn it is has ended. */
private fun DndState.afterTheTurnEnds(): DndState = after(theTurnEnds())

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

private val THE_TROLL_REGAINS_15: Occurrence<DndEvent> = Occurrence.Own(DndEvent.Healed(TROLL, 15))

private val THE_TROLL_MARKED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.OncePerTurnUsed(TROLL, REGENERATION_STOPPED))

private fun theTrollHurt(amount: Int, type: DamageType): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(TROLL, amount, critical = false, massive = false, type = type))

private val RESISTING_FIRE = ActiveEffect(ActiveEffect.Source.of("test:x"), PLAYER, ActiveEffect.What.Changes(Modifier.Resists(DamageType.Fire)), ActiveEffect.Lasts.UntilEnded)

class TrollRegenerationTest {
    @Test
    fun `the troll bearing the mark as its turn comes regains nothing, though the turn passing to it clears the mark`() {
        // Given
        val fight = theFighterFacing(aTroll().copy(usedThisTurn = listOf(REGENERATION_STOPPED)))
        val expected = listOf(THE_TURN_PASSES) to emptyList<Actor.TurnMark>()

        // When
        val passed = fight.theTurnEnds()
        val actual = passed to fight.after(passed).actors.getValue(TROLL).usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid dealt to the troll marks it`() {
        // Given
        val expected = listOf(theTrollHurt(6, DamageType.Acid), THE_TROLL_MARKED)

        // When
        val actual = theFighterFacing().hurtingTheTroll(DamageType.Acid, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the troll burnt on the fighter's turn regains nothing as its next turn starts`() {
        // Given
        val burnt = theFighterFacing().afterTheTrollTakes(DamageType.Fire, 5)
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = burnt.theTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the troll slashed on the fighter's turn regains 15 as its next turn starts`() {
        // Given
        val slashed = theFighterFacing().afterTheTrollTakes(DamageType.Slashing, 5)
        val expected = listOf(THE_TURN_PASSES, THE_TROLL_REGAINS_15)

        // When
        val actual = slashed.theTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire on the troll's own turn stops its next regeneration, not the one its turn began with`() {
        // Given
        val fight = theFighterFacing()
        val expected = listOf(listOf(THE_TURN_PASSES, THE_TROLL_REGAINS_15), listOf(THE_TURN_PASSES), listOf(THE_TURN_PASSES, THE_TROLL_REGAINS_15))

        // When: the fighter's turn ends, so the troll's starts, the troll is burnt on it, and its next two turns start
        val given = fight.theTurnEnds()
        val burnt = fight.after(given).afterTheTrollTakes(DamageType.Fire, 5)
        val stopped = burnt.afterTheTurnEnds().theTurnEnds()
        val again = burnt.afterTheTurnEnds().afterTheTurnEnds().afterTheTurnEnds().theTurnEnds()
        val actual = listOf(given, stopped, again)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire and then acid leave the troll one mark`() {
        // Given
        val expected = listOf(REGENERATION_STOPPED)

        // When
        val actual = theFighterFacing().afterTheTrollTakes(DamageType.Fire, 5).afterTheTrollTakes(DamageType.Acid, 5).actors.getValue(TROLL).usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire its resistance cuts to 0 leaves the troll regenerating`() {
        // Given: 1 Fire damage halved, rounded down
        val resisting = theFighterFacing(aTroll(effects = listOf(RESISTING_FIRE)))
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(THE_TURN_PASSES, THE_TROLL_REGAINS_15)

        // When
        val hurt = resisting.hurtingTheTroll(DamageType.Fire, 1)
        val actual = hurt to resisting.after(hurt).theTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior in the troll's form, burnt, regains nothing as its next turn starts`() {
        // Given: the form's stat block prints the Regeneration that fire stops; from 3 of its own 10 it would regain 7
        val inForm = ActiveEffect(
            ActiveEffect.Source.of("test:form"), PLAYER, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(SRD_TROLL), emptySet())), ActiveEffect.Lasts.UntilEnded,
        )
        val burnt = theFighterFacing(aGoblin(hp = 4, effects = listOf(inForm)))
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = burnt.after(burnt.hurtingTheTroll(DamageType.Fire, 1, whom = GOBLIN)).theTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sorcerer's fire bolt hitting the troll marks it`() {
        // Given: the bolt's d10 rolls 7
        val fight = anArena(thePlayer(SRD_SORCERER) to Square(5, 5), aTroll() to Square(5, 3))
        val expected = listOf(theTrollHurt(7, DamageType.Fire), THE_TROLL_MARKED)

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.ApplyHit(PLAYER, CAST_FIRE_BOLT, TROLL, critical = false, edge = Edge.None, slot = null), fight, ScriptedDice(listOf(7))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire its temporary hit points take all of still marks the troll`() {
        // Given
        val expected = listOf(theTrollHurt(5, DamageType.Fire), THE_TROLL_MARKED)

        // When
        val actual = theFighterFacing(aTroll(tempHp = 10)).hurtingTheTroll(DamageType.Fire, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party-side troll burnt on the fighter's turn is marked and regains nothing as its next turn starts`() {
        // Given
        val fight = theFighterFacing(aTroll(side = Actor.Side.Party))
        val expected = THE_TROLL_MARKED to listOf(THE_TURN_PASSES)

        // When
        val burnt = fight.hurtingTheTroll(DamageType.Fire, 5)
        val actual = burnt.last() to fight.after(burnt).theTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party-side troll dropped by fire and healed before its turn is still marked and regains nothing`() {
        // Given: 20 Fire damage drops it from 5 Hit Points, and it is healed back to 10
        val fight = theFighterFacing(aTroll(hp = 5, side = Actor.Side.Party))
        val expected = THE_TROLL_MARKED to listOf(THE_TURN_PASSES)

        // When
        val dropped = fight.hurtingTheTroll(DamageType.Fire, 20)
        val healed = fight.after(dropped).after(listOf(Occurrence.Own(DndEvent.Healed(TROLL, 10))))
        val actual = dropped.last() to healed.theTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the troll bearing another mark as its turn comes regains 15`() {
        // Given
        val expected = listOf(THE_TURN_PASSES, THE_TROLL_REGAINS_15)

        // When
        val actual = theFighterFacing(aTrollBearingAnotherMark()).theTurnEnds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the troll bearing another mark is still marked by fire`() {
        // Given
        val expected = listOf(theTrollHurt(5, DamageType.Fire), THE_TROLL_MARKED)

        // When
        val actual = theFighterFacing(aTrollBearingAnotherMark()).hurtingTheTroll(DamageType.Fire, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the troll dropped to 0 hit points is defeated at once`() {
        // Given
        val expected = listOf(theTrollHurt(5, DamageType.Slashing), Occurrence.Told(NarrativeEvent.ActorDefeated(TROLL)))

        // When
        val actual = theFighterFacing(aTroll(hp = 5)).hurtingTheTroll(DamageType.Slashing, 5)

        // Then
        assertEquals(expected, actual)
    }
}
