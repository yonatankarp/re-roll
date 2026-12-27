package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.REARGUARD_GOBLIN
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.state.Stacked
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

// A saved attack roll marks the roll a reroll only when it is one, so a save taken up before an Opportunity Attack is
// rolled spends its attacker's Reaction as it is rolled, once, and a mark no run writes is refused where it stands.

private const val THE_FRAME = "save.log.0.events.1.frame"

/** The rearguard goblin's Opportunity Attack at the player, made on the player's turn. */
private val THE_GOBLINS_ATTACK = DndFrame.AttackRoll(REARGUARD_GOBLIN, KnownAction.Id.Printed(0), ActorId.PLAYER, opportunity = true)

/** The fight on the player's turn as the goblin's attack waits to be rolled. */
private fun theAttackWaiting(): FightPoint =
    FightPoint(aFight(fighter(ActorId.PLAYER), goblin(REARGUARD_GOBLIN)), listOf(Stacked.System(THE_GOBLINS_ATTACK)), RngState.fromSeed("bot-0"))

/** The JSON [frame] is saved as, alone in a save. */
private fun savedAsJson(frame: DndFrame): JsonObject {
    val save = Json.parseToJsonElement(dndJsonSaves.write(aSaveHolding(frames = listOf(frame))).text).jsonObject
    return save.getValue("log").jsonArray.single().jsonObject.getValue("events").jsonArray[1].jsonObject.getValue("frame").jsonObject
}

private fun anAttackRollMarked(mark: String) = aSaveTextWith(
    pushed(
        """{"kind":"dnd5.5e:attackRoll","attacker":"player","action":{"is":"printed","index":0},""" +
            """"target":"rearguard:goblin-warrior-1","withoutModifier":false,"opportunity":true,"again":$mark}""",
    ),
)

class RerollMarkSavedTest {
    @Test
    fun `an opportunity attack saved before it is rolled spends its attacker's reaction once when it is taken up and rolled`() {
        // Given
        val loaded = savedAndLoaded(theAttackWaiting())
        val attack = (loaded.stack.single() as Stacked.System).frame
        val expected = listOf(DndEvent.BudgetSpent(REARGUARD_GOBLIN, Actor.Budget.Part.Reaction)) to false

        // When
        val events = THE_RULES.runFrame(attack, loaded.state, SeededDice(loaded.dice)).events
        val actual = events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.BudgetSpent } to
            loaded.state.after(events).actors.getValue(REARGUARD_GOBLIN).budget.reaction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ordinary attack roll is saved with no reroll mark`() {
        // Given
        val expected = null

        // When
        val actual = savedAsJson(THE_GOBLINS_ATTACK)["again"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reroll of an opportunity attack is saved marked as one`() {
        // Given
        val expected = Json.parseToJsonElement("true")

        // When
        val actual = savedAsJson(THE_GOBLINS_ATTACK.copy(again = true))["again"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll marked as no reroll, which no run writes, is malformed at its step`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_FRAME))

        // When
        val actual = dndJsonSaves.read(anAttackRollMarked("false"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll whose reroll mark is no truth is malformed at its mark, refused and not thrown`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_FRAME.again"))

        // When
        val actual = dndJsonSaves.read(anAttackRollMarked("\"yes\""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll marked as a reroll is read back as one`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(anAttackRollMarked("true")) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }
}
