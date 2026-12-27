package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The giant crocodile (CrocodileFixture) on 5,4, its turn: its Bite reaches 5 feet, its Tail 10 and may not target the
// creature the crocodile grapples. The fighter beside it on 5,5, Grappled by the crocodile or by a goblin; an ally on 5,6,
// 10 feet off.

private val CROCODILE = ActorId("crocodile")
private val BITE = KnownAction.Id.Printed(0)
private val TAIL = KnownAction.Id.Printed(1)

private fun theCrocodileBeside(heldBy: ActorId?): DndState = anArena(
    fighter(CROCODILE, Actor.Side.Enemy, hp = 85, statBlock = A_CROCODILE) to Square(5, 4),
    thePlayer(SRD_FIGHTER, effects = listOfNotNull(heldBy?.let { given(Condition.Grappled, by = it) })) to Square(5, 5),
    anAlly() to Square(5, 6),
)

// The fighter on 5,5, its turn, beside a goblin on 5,4 that it grapples or not.
private fun theFighterBesideAGoblin(held: Boolean): DndState = anArena(
    thePlayer(SRD_FIGHTER) to Square(5, 5),
    aGoblin(effects = listOfNotNull(given(Condition.Grappled, by = ActorId.PLAYER).takeIf { held })) to Square(5, 4),
)

private fun DndState.weaponAttacksOffered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("weapon:") }

private fun DndState.attacksOffered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

// The attacks rolled, each by its action and target, once the crocodile bites the fighter on dice showing [faces].
private fun DndState.bitingTheFighter(vararg faces: Int): List<Pair<KnownAction.Id?, ActorId>> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(Option.Id("monster:0|player")), *faces).events
        .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against as? DndEvent.RollReported.Against.Attack }
        .map { it.action to it.target }

class TailSparesTheGrappledTest {
    @Test
    fun `the tail is not offered at the creature the crocodile grapples, the bite is`() {
        // Given
        val fight = theCrocodileBeside(heldBy = CROCODILE)
        val expected = listOf("monster:0|player", "monster:1|ally")

        // When
        val actual = fight.attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tail is offered at a creature another grapples`() {
        // Given
        val fight = theCrocodileBeside(heldBy = GOBLIN)
        val expected = listOf("monster:0|player", "monster:1|player", "monster:1|ally")

        // When
        val actual = fight.attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `biting a creature it does not grapple makes both attacks at it`() {
        // Given
        val fight = theCrocodileBeside(heldBy = null)
        val expected = listOf<Pair<KnownAction.Id?, ActorId>>(BITE to ActorId.PLAYER, TAIL to ActorId.PLAYER)

        // When
        val actual = fight.bitingTheFighter(1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `biting the creature it grapples makes no tail attack at it`() {
        // Given
        val fight = theCrocodileBeside(heldBy = CROCODILE)
        val expected = listOf<Pair<KnownAction.Id?, ActorId>>(BITE to ActorId.PLAYER)

        // When
        val actual = fight.bitingTheFighter(1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's weapons are still offered at the goblin it grapples`() {
        // Given
        val expected = theFighterBesideAGoblin(held = false).weaponAttacksOffered()

        // When
        val actual = theFighterBesideAGoblin(held = true).weaponAttacksOffered()

        // Then
        assertEquals(expected, actual)
    }
}
