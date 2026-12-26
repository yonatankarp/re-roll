package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Moving on a turn: the turn offers Move while there is somewhere to go, the move asks where, and the turn is asked
// again with what is left. The fighter in the roadside fight, on 2,4, its turn first.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option

private fun DndState.turn() = requireNotNull(THE_RULES.nextDecision(this))


/** Where the fighter is asked to move, once it chooses to. */
private fun DndState.whereTo(): Decision<DndFrame, DndResume> {
    val moving = THE_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Move(30)), this, noDice())
    return when (val next = moving.next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("Moving ran ${next.frame}")
    }
}

/** The fight once the fighter has moved to [to], as the rules play the move. */
private fun DndState.movedTo(to: Square): DndState {
    val result = THE_RULES.runFrame(DndFrame.Move(PLAYER, to), this, noDice())
    return result.next.fold(after(result.events)) { state, next ->
        when (next) {
            is Next.Run -> state.after(THE_RULES.runFrame(next.frame, state, noDice()).events)
            is Next.Ask -> error("A move asked ${next.decision.id}")
        }
    }
}

class MovingTurnTest {
    @Test
    fun `a turn with somewhere to go offers its attacks, to move the whole speed, its tactics, then to end it`() {
        // Given
        val expected = Question(
            "dnd5.5e:turn:player:1:ab0", PLAYER, "Round 1: player's turn (12 HP).",
            SHOOTING_THE_ROADSIDE_GOBLINS + SECOND_WIND_OPTION + moveOption(30) + THE_PLAYERS_TACTICS +
                studyOption(ROADSIDE_GOBLIN_1) + studyOption(ROADSIDE_GOBLIN_2) + PASS,
        )

        // When
        val actual = aRoadsideFight().turn().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature held in place is offered no move`() {
        // Given
        val grappled = aRoadsideFight().withPlayer { it.copy(effects = listOf(conditioned(Condition.Grappled))) }
        val expected = SHOOTING_THE_ROADSIDE_GOBLINS + SECOND_WIND_OPTION + DODGE_OPTION + escapeOption(PLAYER, 13) +
            DISENGAGE_OPTION + studyOption(ROADSIDE_GOBLIN_1) + studyOption(ROADSIDE_GOBLIN_2) + PASS

        // When
        val actual = grappled.turn().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving asks where, the squares beside a foe first and the nearest of those cheapest`() {
        // Given
        val fight = aRoadsideFight()
        val expected = listOf(
            "dnd5.5e:moveTo:player:0", "Where does player move?",
            "8,3 I4 (30 ft)", "8,4 I5 (30 ft)", "8,5 I6 (30 ft)", "8,6 I7 (30 ft)", "8,7 I8 (30 ft)",
            "7,2 H3 (25 ft)", "stay Stay where you are", "78",
        )

        // When
        val asked = fight.whereTo()
        val options = asked.options.map { "${it.id} ${it.label}" }
        val actual = listOf(asked.id, asked.prompt) + options.take(6) + options.last() + "${options.size}"

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares are offered by the nearest standing foe, then by what they cost`() {
        // Given
        val fight = aRoadsideFight().standing(PLAYER, Square(6, 5)).disengaged()
        val expected = OFFERED_FROM_6_5

        // When
        val actual = fight.whereTo().options.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move out of every foe's reach finishes there for what the way costs, then asks whether the fight is over`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>() to
            listOf(Next.Run(DndFrame.FinishMove(PLAYER, Square(5, 5), 15, path = through("2,4 3,3 4,4 5,5"))), Next.Run(DndFrame.CheckCombatEnd))

        // When
        val actual = THE_RULES.runFrame(DndFrame.Move(PLAYER, Square(5, 5)), aRoadsideFight(), noDice())
            .let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after moving 15 feet the turn offers the 15 left`() {
        // Given
        val expected = Question(
            "dnd5.5e:turn:player:1:ab15", PLAYER, "Round 1: player's turn (12 HP).",
            SHOOTING_THE_ROADSIDE_GOBLINS + SECOND_WIND_OPTION + moveOption(15) + THE_PLAYERS_TACTICS +
                studyOption(ROADSIDE_GOBLIN_1) + studyOption(ROADSIDE_GOBLIN_2) + PASS,
        )

        // When
        val actual = aRoadsideFight().movedTo(Square(5, 5)).turn().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after moving 15 feet the creature goes on from where it stands with what is left`() {
        // Given
        val expected = AFTER_MOVING_15

        // When
        val actual = aRoadsideFight().movedTo(Square(5, 5)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after moving its whole speed beside both goblins the turn offers no move, only attacks, tactics and the end`() {
        // Given
        val goblins = listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2)
        fun atBoth(key: String) = goblins.map { attackOption(key, it, "unhurt") }
        val attacks = atBoth("weapon:srd52:item/longsword") + atBoth("weapon:srd52:item/shortbow") + SECOND_WIND_OPTION +
            atBoth("unarmed-strike")
        val expected = "dnd5.5e:turn:player:1:ab30" to attacks + THE_PLAYERS_TACTICS + studyOption(ROADSIDE_GOBLIN_1) + studyOption(ROADSIDE_GOBLIN_2) +
            grapplingAndShoving(ROADSIDE_GOBLIN_1) + grapplingAndShoving(ROADSIDE_GOBLIN_2) + PASS

        // When
        val actual = aRoadsideFight().movedTo(Square(5, 5)).movedTo(Square(8, 5)).turn().let { it.id to it.options }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `staying where it is changes nothing`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = THE_RULES.runFrame(DndFrame.Stay(PLAYER), aRoadsideFight(), noDice()).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move to a square out of reach is a fault`() {
        // Given
        val expected = "player can't reach Square(x=15, y=5)"

        // When
        val actual = assertFailsWith<IllegalStateException> {
            THE_RULES.runFrame(DndFrame.Move(PLAYER, Square(15, 5)), aRoadsideFight(), noDice())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answering where to move with a square runs the move there`() {
        // Given
        val asked = aRoadsideFight().whereTo()
        val expected: DndFrame = DndFrame.Move(PLAYER, Square(8, 3))

        // When
        val actual = asked.answered(Option.Id("8,3"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answering where to move with stay runs the staying`() {
        // Given
        val asked = aRoadsideFight().whereTo()
        val expected: DndFrame = DndFrame.Stay(PLAYER)

        // When
        val actual = asked.answered(Option.Id("stay"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard too weak for the chain mail it wears moves 10 feet less`() {
        // Given
        val weighedDown = aRunAs(SRD_WIZARD).fighting(ROADSIDE_FIGHT, "start-0").withPlayer {
            it.copy(inventory = Actor.Inventory(listOf(srdItem("chain-mail")), emptyList()))
        }
        val expected = listOf(moveOption(20), dashOption(20), DODGE_OPTION, DISENGAGE_OPTION) +
            studyOption(ROADSIDE_GOBLIN_1) + studyOption(ROADSIDE_GOBLIN_2) + PASS

        // When
        val actual = weighedDown.turn().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin is no foe to move beside`() {
        // Given
        val fight = aRoadsideFight().standing(PLAYER, Square(6, 5)).let { fight ->
            DndState(
                fight.actors.values.map { if (it.id == ROADSIDE_GOBLIN_1) it.copy(hp = 0) else it },
                fight.gold, fight.difficulty, fight.combat,
            )
        }
        val expected = listOf("8,5", "8,6", "8,7", "9,5", "9,7", "10,5", "10,6", "10,7", "7,4", "7,5", "7,6", "7,7")

        // When
        val actual = fight.whereTo().options.take(12).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after moving 15 feet the move is asked again under another id, with what is left`() {
        // Given
        val expected = listOf("dnd5.5e:moveTo:player:15", "8,3 I4 (15 ft)", "8,4 I5 (15 ft)", "8,5 I6 (15 ft)")

        // When
        val asked = aRoadsideFight().standing(PLAYER, Square(5, 5), moved = 15).whereTo()
        val actual = listOf(asked.id) + asked.options.take(3).map { "${it.id} ${it.label}" }

        // Then
        assertEquals(expected, actual)
    }
}
