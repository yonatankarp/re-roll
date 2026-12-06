package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.roguePregenFightingWithTwoWeapons
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The off-hand attack: an attack with a Light weapon marks the turn, and then another Light melee weapon (or a second
// of the same at hand) may attack a foe in reach, for the Bonus Action, or free once a turn with a weapon whose Nick the
// character mastered. It deals no damage from the ability modifier, unless with Two-Weapon Fighting. The rogue (or
// fighter) on 5,5, its action spent, and a goblin warrior beside it on 5,4.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val MOVE = moveOption(30)
private const val SHORTSWORD_SWUNG = "light:weapon:srd52:item/shortsword"
private const val DAGGER_SWUNG = "light:weapon:srd52:item/dagger"
private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private fun offHandOption(weapon: String, nick: Boolean = false) = Option(
    Option.Id("tactic:offhand|goblin|weapon:srd52:item/$weapon"),
    "Off-hand weapon:srd52:item/$weapon: goblin (unhurt)" + if (nick) ", with Nick" else "",
)

private fun aPlayerAfterItsAttack(
    player: Actor,
    carrying: List<String>,
    vararg marks: String,
    budget: Actor.Budget = ACTION_SPENT,
    goblinAt: Square = Square(5, 4),
) = anArena(
    player.copy(
        inventory = Actor.Inventory(carrying.map(::srdItem), emptyList()), budget = budget, usedThisTurn = marks.map { Actor.TurnMark.of(it) },
    ) to Square(5, 5),
    aGoblin() to goblinAt,
)

private fun theRogueAfter(carrying: List<String>, vararg marks: String, budget: Actor.Budget = ACTION_SPENT) =
    aPlayerAfterItsAttack(thePlayer(SRD_ROGUE), carrying, *marks, budget = budget)

private fun theFighterAfter(carrying: List<String>, vararg marks: String, budget: Actor.Budget = ACTION_SPENT) =
    aPlayerAfterItsAttack(thePlayer(SRD_FIGHTER), carrying, *marks, budget = budget)

private fun DndState.taking(choice: TurnChoice) =
    TACTIC_RULES.runFrame(DndFrame.TakeAction(PLAYER, choice), this, noDice()).let { it.events to it.next }

private fun offHandAttack(weapon: String, withoutModifier: Boolean = true) = listOf(
    Next.Run(DndFrame.AttackRoll(PLAYER, KnownAction.Id.Wielded(srdItem(weapon)), GOBLIN, withoutModifier)),
    Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)),
)

class OffHandTest {
    @Test
    fun `a rogue's shortsword attack marks the turn for the off-hand`() {
        // Given
        val fight = theRogueAfter(listOf("shortsword", "shortsword"), budget = Actor.Budget.Whole)
        val choice = TurnChoice.Use(SHORTSWORD, GOBLIN, UNHURT)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of(SHORTSWORD_SWUNG))),
        )

        // When
        val actual = fight.taking(choice).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shortbow, no light weapon, marks nothing`() {
        // Given
        val fight = theRogueAfter(listOf("shortsword", "shortbow"), budget = Actor.Budget.Whole)
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)))

        // When
        val actual = fight.taking(TurnChoice.Use(SHORTBOW, GOBLIN, UNHURT)).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with a second shortsword may attack with it off-hand`() {
        // Given
        val expected = listOf(MOVE, offHandOption("shortsword"), PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with one shortsword and no other light weapon has no off-hand attack`() {
        // Given
        val expected = listOf(MOVE, PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortbow"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a longsword, no light weapon, is no off-hand weapon`() {
        // Given
        val expected = listOf(MOVE, PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "longsword"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the shortsword the dagger may attack off-hand`() {
        // Given
        val expected = listOf(MOVE, offHandOption("dagger"), PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "dagger"), SHORTSWORD_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the dagger the shortsword may attack off-hand`() {
        // Given
        val expected = listOf(MOVE, offHandOption("shortsword"), PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "dagger"), DAGGER_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a thrown dagger either light weapon may attack off-hand`() {
        // Given
        val thrown = "light:throw:srd52:item/dagger"
        val expected = listOf(MOVE, offHandOption("dagger"), offHandOption("shortsword"), PASS)

        // When
        val actual = theRogueAfter(listOf("dagger", "shortsword"), thrown).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no second off-hand attack in a turn`() {
        // Given
        val expected = listOf(MOVE, PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG, "offhand").offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent the rogue has no off-hand attack`() {
        // Given
        val expected = listOf(MOVE, PASS)

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG, budget = ACTION_AND_BONUS_ACTION_SPENT)
            .offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin out of the shortsword's reach is no off-hand target`() {
        // Given
        val fight = aPlayerAfterItsAttack(
            thePlayer(SRD_ROGUE), listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG, goblinAt = Square(5, 3),
        )
        val expected = listOf(MOVE, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's second dagger attacks off-hand with nick`() {
        // Given
        val expected = listOf(SECOND_WIND_OPTION, MOVE, offHandOption("dagger", nick = true), PASS)

        // When
        val actual = theFighterAfter(listOf("dagger", "dagger"), DAGGER_SWUNG).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nick lets the fighter attack off-hand with its bonus action spent`() {
        // Given
        val expected = listOf(MOVE, offHandOption("dagger", nick = true), PASS)

        // When
        val actual = theFighterAfter(listOf("dagger", "dagger"), DAGGER_SWUNG, budget = ACTION_AND_BONUS_ACTION_SPENT).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nick used and the bonus action spent leave no off-hand attack`() {
        // Given
        val expected = listOf(MOVE, PASS)

        // When
        val actual = theFighterAfter(
            listOf("dagger", "dagger"), DAGGER_SWUNG, "mastery:nick", budget = ACTION_AND_BONUS_ACTION_SPENT,
        ).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's off-hand attack spends its bonus action and leaves out its modifier`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("offhand"))),
        ) to offHandAttack("shortsword")

        // When
        val actual = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG)
            .taking(TurnChoice.OffHand(SHORTSWORD, GOBLIN, UNHURT, nick = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's off-hand dagger with nick costs only nick's use`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("mastery:nick"))),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("offhand"))),
        ) to offHandAttack("dagger")

        // When
        val actual = theFighterAfter(listOf("dagger", "dagger"), DAGGER_SWUNG)
            .taking(TurnChoice.OffHand(DAGGER, GOBLIN, UNHURT, nick = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue fighting with two weapons keeps its modifier off-hand`() {
        // Given
        val styled = thePlayer(SRD_ROGUE).copy(build = roguePregenFightingWithTwoWeapons().built())
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("offhand"))),
        ) to offHandAttack("shortsword", withoutModifier = false)

        // When
        val actual = aPlayerAfterItsAttack(styled, listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG)
            .taking(TurnChoice.OffHand(SHORTSWORD, GOBLIN, UNHURT, nick = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an off-hand attack to make keeps the turn open after the action`() {
        // Given
        val held = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG).withPlayer {
            it.copy(effects = listOf(given(Condition.Grappled, by = GOBLIN)))
        }
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = TACTIC_RULES.runFrame(DndFrame.AfterAction(PLAYER), held, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no light weapon swung the held rogue's turn ends after the action`() {
        // Given
        val held = theRogueAfter(listOf("shortsword", "shortsword")).withPlayer {
            it.copy(effects = listOf(given(Condition.Grappled, by = GOBLIN)))
        }
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = TACTIC_RULES.runFrame(DndFrame.AfterAction(PLAYER), held, noDice()).events

        // Then
        assertEquals(expected, actual)
    }
}
