package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A hidden creature gives itself away by attacking: once the roll is reported, its Hide's effects end, hit or miss,
// though not while the player is still asked whether to reroll a miss with Heroic Inspiration. While hidden it
// provokes no Opportunity Attack. The rogue (shortsword, +5) on 5,5 and a goblin warrior (Armor Class 15) on 5,4.

private val PLAYER = ActorId.PLAYER
private val GIVEN_AWAY = Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null))

private fun theHiddenRogueBesideAGoblin(heroicInspiration: Boolean = false) = anArena(
    thePlayer(SRD_ROGUE, effects = hiding(PLAYER)).copy(heroicInspiration = heroicInspiration) to Square(5, 5),
    aGoblin() to Square(5, 4),
)

private fun DndState.rolling(attacker: ActorId, action: KnownAction.Id, target: ActorId, vararg faces: Int) =
    TACTIC_RULES.runFrame(DndFrame.AttackRoll(attacker, action, target), this, ScriptedDice(faces.toList()))

class HiddenTest {
    @Test
    fun `the hidden rogue hitting a goblin, with advantage for being unseen, gives itself away`() {
        // Given
        val expected = listOf(lightAttack(PLAYER, SHORTSWORD), reported(PLAYER, SHORTSWORD, 12, 17, GOBLIN, 15, A_HIT, setAside = 5), GIVEN_AWAY)

        // When
        val actual = theHiddenRogueBesideAGoblin().rolling(PLAYER, SHORTSWORD, GOBLIN, 12, 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hidden rogue missing a goblin gives itself away too`() {
        // Given
        val expected = listOf(lightAttack(PLAYER, SHORTSWORD), reported(PLAYER, SHORTSWORD, 2, 7, GOBLIN, 15, A_MISS, setAside = 1), GIVEN_AWAY)

        // When
        val actual = theHiddenRogueBesideAGoblin().rolling(PLAYER, SHORTSWORD, GOBLIN, 2, 1).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hidden rogue asked whether to reroll a miss is not given away yet`() {
        // Given
        val expected = listOf(lightAttack(PLAYER, SHORTSWORD), reported(PLAYER, SHORTSWORD, 2, 7, GOBLIN, 15, A_MISS, setAside = 1)) to "dnd5.5e:inspiration:player"

        // When
        val result = theHiddenRogueBesideAGoblin(heroicInspiration = true).rolling(PLAYER, SHORTSWORD, GOBLIN, 2, 1)
        val asked = result.next.single()
        val actual = result.events to when (asked) {
            is Next.Ask -> asked.decision.id
            is Next.Run -> null
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hidden rogue hitting a helped goblin ends the help before giving itself away`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_ROGUE, effects = hiding(PLAYER)) to Square(5, 5),
            aGoblin(effects = listOf(openedBy(ALLY))) to Square(5, 4),
        )
        val expected = listOf(
            lightAttack(PLAYER, SHORTSWORD),
            reported(PLAYER, SHORTSWORD, 12, 17, GOBLIN, 15, A_HIT, setAside = 5),
            Occurrence.Own(DndEvent.EffectEnded(GOBLIN, ActiveEffect.Source.of("tactic:help"), ALLY)),
            GIVEN_AWAY,
        )

        // When
        val actual = fight.rolling(PLAYER, SHORTSWORD, GOBLIN, 12, 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden goblin hitting the fighter gives itself away`() {
        // Given
        val fight = anArena(aGoblin(effects = hiding(GOBLIN)) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(
            reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT, setAside = 5),
            Occurrence.Own(DndEvent.EffectEnded(GOBLIN, ActiveEffect.Source.of("tactic:hide"), null)),
        )

        // When
        val actual = fight.rolling(GOBLIN, SCIMITAR, PLAYER, 18, 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue marked hidden but not invisible attacks without advantage and is given away`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_ROGUE, effects = hiding(PLAYER).drop(1)) to Square(5, 5), aGoblin() to Square(5, 4),
        )
        val expected = Attacked(listOf(lightAttack(PLAYER, SHORTSWORD), reported(PLAYER, SHORTSWORD, 12, 17, GOBLIN, 15, A_HIT), GIVEN_AWAY), listOf(12))

        // When
        val actual = attacked(fight, PLAYER, SHORTSWORD, GOBLIN, 12, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden fighter stepping out of a goblin's reach provokes nothing`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = hiding(PLAYER).drop(1)) to Square(5, 5), aGoblin() to Square(5, 4),
        )
        val expected = emptyList<Occurrence<DndEvent>>() to
            listOf(Next.Run(DndFrame.FinishMove(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))), Next.Run(DndFrame.CheckCombatEnd))

        // When
        val actual = TACTIC_RULES.runFrame(DndFrame.Move(PLAYER, Square(5, 7)), fight, noDice()).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden fighter flees for no opportunity attack`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = hiding(PLAYER).drop(1)) to Square(5, 5), aGoblin() to Square(5, 4),
        ).thatThePartyMayFlee()
        val expected = listOf(fleeOption(0))

        // When
        val actual = fight.offeredTurn().filter { it.id == fleeOption().id }

        // Then
        assertEquals(expected, actual)
    }
}
