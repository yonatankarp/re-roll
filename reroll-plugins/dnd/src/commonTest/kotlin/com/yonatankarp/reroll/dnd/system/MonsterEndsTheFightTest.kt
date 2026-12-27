package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin warrior's blow that ends the fight on its own turn, in a fight the story carries on from after a defeat:
// what it had queued after its action does nothing once the fight is over. The wizard at 2 Hit Points stands alone on
// 5,5 beside the goblin on 5,4, and the goblin's turn comes first.

private val PLAYER = ActorId.PLAYER

private val DEFEAT_CONTINUES = Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = true)

private fun aGoblinBesideTheHurtWizard() = anArena(
    aGoblin() to Square(5, 4),
    thePlayer(SRD_WIZARD, hp = 2) to Square(5, 5),
    options = DEFEAT_CONTINUES,
)

private val SLASHING_AT_THE_WIZARD = Option.Id("monster:0|player")

/** What [answer] on [this] fight's turn comes to as the engine plays it, every frame it queues run, on the seed named. */
private fun DndState.playedThrough(answer: Option.Id, seed: String): List<Occurrence<DndEvent>> {
    val dice = seeded(seed)
    val frames = ArrayDeque(listOf(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer)))
    var now = this
    val events = mutableListOf<Occurrence<DndEvent>>()
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, dice)
        events += result.events
        now = now.after(result.events)
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> error("Asked ${next.decision.id}")
            }
        }
    }
    return events
}

class MonsterEndsTheFightTest {
    @Test
    fun `a goblin downing the last of the party where the story carries on ends the fight and then does nothing more`() {
        // Given: on run-1 the goblin rolls a 20 and its doubled scimitar dice deal 9
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Action)),
            reported(GOBLIN, SCIMITAR, 20, 24, PLAYER, 12, A_CRITICAL_HIT),
            damagedBy(PLAYER, 9, DamageType.Slashing, critical = true),
            downed(PLAYER),
            Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Defeat)),
            Occurrence.Own(DndEvent.CombatEnded),
        )

        // When
        val actual = aGoblinBesideTheHurtWizard().playedThrough(SLASHING_AT_THE_WIZARD, "run-1")

        // Then
        assertEquals(expected, actual)
    }
}
