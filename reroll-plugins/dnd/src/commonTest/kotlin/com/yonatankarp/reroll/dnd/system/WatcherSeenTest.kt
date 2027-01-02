package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The watcher (WatcherFixture) on 5,1, its turn: its Gaze is made only at a creature it sees, its Slam at any. The
// fighter on 5,2, Invisible or not.

private val WATCHER = ActorId("watcher")
private val GAZE = KnownAction.Id.Printed(0)
private val SLAM = KnownAction.Id.Printed(1)

private fun theWatcherFacing(invisible: Boolean): DndState = anArena(
    fighter(WATCHER, Actor.Side.Enemy, hp = 30, statBlock = A_WATCHER) to Square(5, 1),
    thePlayer(SRD_FIGHTER, effects = listOfNotNull(given(Condition.Invisible, by = ActorId.PLAYER).takeIf { invisible })) to Square(5, 2),
)

private fun DndState.attacksOffered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

class WatcherSeenTest {
    @Test
    fun `an attack printed only at a creature it can see is offered at a foe it sees`() {
        // Given
        val expected = listOf("monster:0|player", "monster:1|player")

        // When
        val actual = theWatcherFacing(invisible = false).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack printed only at a creature it can see is not offered at a foe it does not see, the other attack is`() {
        // Given
        val expected = listOf("monster:1|player")

        // When
        val actual = theWatcherFacing(invisible = true).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack printed only at a creature it can see is not made at a foe it no longer sees`() {
        // Given
        val expected = listOf<AttackAim>(AttackAim.Unmade, AttackAim.At(ActorId.PLAYER))

        // When
        val fight = theWatcherFacing(invisible = true)
        val actual = listOf(GAZE, SLAM).map { fight.aimOf(WATCHER, it, ActorId.PLAYER, ARENA_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in the watcher's form aims its gaze only at a foe it sees, as the form prints it`() {
        // Given
        val form = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(A_WATCHER), emptySet())),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = anArena(
            aGoblin(effects = listOf(form)) to Square(5, 1),
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Invisible, by = ActorId.PLAYER))) to Square(5, 2),
        )
        val expected = listOf("monster:1|player")

        // When
        val actual = fight.attacksOffered()

        // Then
        assertEquals(expected, actual)
    }
}
