package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What Guiding Bolt's hit leaves: after its 4d6 Radiant, the next attack roll at the target before the end of the
// cleric's next turn has Advantage. The cleric on 5,5, a goblin warrior 20 feet off on 5,1.

private val PLAYER = ActorId.PLAYER

private fun facingTheGoblin(hp: Int) = anArena(aCleric(1) to Square(5, 5), aGoblin(hp = hp) to Square(5, 1))

private fun DndState.hitBy(action: KnownAction.Id, slot: Spell.Level?, vararg faces: Int): List<Occurrence<DndEvent>> {
    val hit = DndFrame.ApplyHit(PLAYER, action, GOBLIN, critical = false, edge = Edge.None, slot = slot)
    return ARENA_RULES.runFrame(hit, this, ScriptedDice(faces.toList())).events
}

private val THE_GOBLIN_OPENED: Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.EffectAdded(
        GOBLIN,
        ActiveEffect(
            ActiveEffect.Source.of(GUIDING_BOLT_KEY), PLAYER, ActiveEffect.What.Changes(Modifier.OpenToTheNextAttack),
            ActiveEffect.Lasts.UntilCastersNextTurnEnds,
        ),
    ),
)

class GuidingBoltRiderTest {
    @Test
    fun `its hit leaves the goblin open to the next attack until the end of the cleric's next turn, after the damage`() {
        // Given
        val fight = facingTheGoblin(hp = 20)
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 10, false, false, DamageType.Radiant)), THE_GOBLIN_OPENED)

        // When
        val actual = fight.hitBy(CAST_GUIDING_BOLT, Spell.Level.of(1), 1, 2, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the bolt drops is still left open, once it is defeated`() {
        // Given
        val fight = facingTheGoblin(hp = 10)
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 10, false, false, DamageType.Radiant)), Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)),
            THE_GOBLIN_OPENED,
        )

        // When
        val actual = fight.hitBy(CAST_GUIDING_BOLT, Spell.Level.of(1), 1, 2, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit with the mace leaves nothing on the goblin`() {
        // Given
        val fight = facingTheGoblin(hp = 20)
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 5, false, false, DamageType.Bludgeoning)))

        // When
        val actual = fight.hitBy(MACE, null, 4)

        // Then
        assertEquals(expected, actual)
    }
}
