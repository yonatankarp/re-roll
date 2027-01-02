package com.yonatankarp.reroll.dnd.view.cue

import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What the board plays of Hollis Brand falling to one hit of Goblin Warrior 1's at the roadside, its scimitar (1d6 + 2
// Slashing) then the mark it left on Hollis (1d6 Force), dealt by the rules with the party's share of the roadside
// fight's damage: one fall, in the words told of it.

/** The mark of 1d6 Force Goblin Warrior 1 left on Hollis, as Hunter's Mark leaves. */
private val THE_GOBLINS_MARK = ActiveEffect(
    ActiveEffect.Source.of("test:mark"), ROADSIDE_GOBLIN_1,
    ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force)), ActiveEffect.Lasts.UntilEnded,
)

/** The falls the board plays of the goblin's hit on Hollis at [hp], marked, its dice showing [faces]. */
private fun fallsOfHollisAt(hp: Int, vararg faces: Int, critical: Boolean = false): List<Cue> {
    val fight = THE_ROADSIDE.withHollis(hp = hp, effects = listOf(THE_GOBLINS_MARK))
    val hit = DndFrame.ApplyHit(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(0), ActorId.PLAYER, critical, Edge.None)
    val events = THE_RULES.runFrame(hit, fight, ScriptedDice(faces.toList())).events
    return events.fold(fight to emptyList<Cue>()) { (state, cues), occurrence ->
        val after: DndState = (occurrence as? Occurrence.Own)?.let { state.apply(it.event) } ?: state
        after to (cues + listOfNotNull(THE_VIEW.cue(occurrence, state)))
    }.second.filterIsInstance<Cue.Down>()
}

class FallenCueTest {
    @Test
    fun `hollis dropped by the scimitar and killed outright by the mark falls once, defeated`() {
        // Given: a Critical Hit; at 1, the party's share of 14 Slashing, 10, leaves 9 over, under Hollis's maximum of
        // 12, and its share of 12 Force, 8, leaves 17 over in all
        val expected = listOf(Cue.Down(ActorId.PLAYER, "Hollis Brand is defeated."))

        // When
        val actual = fallsOfHollisAt(1, 6, 6, 6, 6, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis dropped by the scimitar short of the maximum falls once, down`() {
        // Given: at 1, the party's shares of 3 Slashing and 1 Force, 2 and 1, leave 2 over in all
        val expected = listOf(Cue.Down(ActorId.PLAYER, "Hollis Brand is down!"))

        // When
        val actual = fallsOfHollisAt(1, 1, 1)

        // Then
        assertEquals(expected, actual)
    }
}
