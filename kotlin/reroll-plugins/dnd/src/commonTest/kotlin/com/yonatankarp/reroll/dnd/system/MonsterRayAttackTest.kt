package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's spell attack that throws projectiles, as Scorching Ray its Spellcasting casts, made alone throws each
// of its rays at the one target, every one its own attack roll, and never more: a Multiattack does not repeat it, and as
// the step of a Multiattack routine that it replaces one attack of, it throws one ray. A creature barred from spells (as
// Befuddlement bars it) throws none. The monster on 5,4, its turn, 200 Hit Points, the fighter (Armor Class 19) on 5,5,
// unless the test says otherwise.

private val PLAYER = ActorId.PLAYER
private val MONSTER = ActorId("m")

private val BARRED = ActiveEffect(
    ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded,
)

/** [statBlock] on 5,4, barred from spells where [barred] says, its turn, with the fighter at [player]. */
private fun aFight(statBlock: ContentId, barred: Boolean = false, player: Square = Square(5, 5)): DndState = anArena(
    aGoblin(MONSTER, effects = listOfNotNull(BARRED.takeIf { barred }), hp = 200, statBlock = statBlock) to Square(5, 4),
    thePlayer(SRD_FIGHTER) to player,
)

private fun DndState.attacksOffered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

private fun rayAt(place: Int) = TurnChoice.Use(KnownAction.Id.Printed(place), PLAYER, TurnChoice.Use.Looks.HitPoints(12))

/** The attack rolls the monster's choice of its action at [place] at the player queues. */
private fun DndState.choosing(place: Int): List<KnownAction.Id> =
    ARENA_RULES.runFrame(DndFrame.TakeAction(MONSTER, rayAt(place)), this, noDice()).next
        .mapNotNull { ((it as? Next.Run)?.frame as? DndFrame.AttackRoll)?.action }

private fun printed(vararg places: Int) = places.map { KnownAction.Id.Printed(it) }

class MonsterRayAttackTest {
    @Test
    fun `scorching ray made alone throws its three rays and no multiattack's more`() {
        // Given
        val expected = printed(0, 0, 0)

        // When
        val actual = aFight(LONE_SCORCHING_RAY).choosing(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scorching ray in place of one rend makes two rends and throws one ray`() {
        // Given
        val expected = printed(0, 0, 1)

        // When
        val actual = aFight(RENDS_OR_SCORCHING_RAY).choosing(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scorching ray of limited use throws its three rays`() {
        // Given
        val expected = printed(0, 0, 0)

        // When
        val actual = aFight(DAILY_SCORCHING_RAY).choosing(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster barred from spells is offered no scorching ray`() {
        // Given
        val expected = listOf("monster:0|player")

        // When
        val actual = aFight(RENDS_OR_SCORCHING_RAY, barred = true).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster barred from spells threatens nothing with its scorching ray alone`() {
        // Given
        val barred = aFight(LONE_SCORCHING_RAY, barred = true)
        val expected = 0.0

        // When
        val actual = barred.threat(barred.actors.getValue(MONSTER), ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ray rolls its own attack, a miss between two hits dealing nothing`() {
        // Given: the fighter 30 feet off, so the rays have no Disadvantage; a 15 hits at 23 and a 2 misses at 10
        val fight = aFight(LONE_SCORCHING_RAY, player = Square(5, 10))
        val ray = KnownAction.Id.Printed(0)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(MONSTER, Actor.Budget.Part.Action)),
            reported(MONSTER, ray, 15, 23, PLAYER, 19, A_HIT),
            Occurrence.Own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Fire)),
            reported(MONSTER, ray, 2, 10, PLAYER, 19, A_MISS),
            reported(MONSTER, ray, 15, 23, PLAYER, 19, A_HIT),
            Occurrence.Own(DndEvent.Damaged(PLAYER, 2, false, false, DamageType.Fire)),
        )

        // When
        val actual = fight.played(DndFrame.TakeAction(MONSTER, rayAt(0)), 15, 3, 4, 2, 15, 1, 1).events

        // Then
        assertEquals(expected, actual)
    }
}
