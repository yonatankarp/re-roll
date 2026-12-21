package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import kotlin.test.Test
import kotlin.test.assertEquals

// Every choice of a turn is paid once, in one place: the part of its turn before what it does, the movement it spends
// after it, and a spell or feature whose creatures or area are chosen next only once they are. Each entry is what the
// creature pays, with its place among the events the choice gives (TurnCostFixture).

private val PLAYER = ActorId.PLAYER
private val ACTION = listOf("0:Action")
private val BONUS_ACTION = listOf("0:BonusAction")
private val NOTHING = emptyList<String>()
private val GOBLINS = listOf("roadside:goblin-warrior-1", "roadside:goblin-warrior-2", "goblin")

/** What the fighter's weapons, Second Wind, movement, tactics and passing cost it on the field. */
private val THE_FIGHTERS_TURN: Map<String, List<String>> =
    mapOf("weapon:srd52:item/longsword|goblin" to ACTION) + GOBLINS.associate { "weapon:srd52:item/shortbow|$it" to ACTION } +
        mapOf(
            "feature:srd52:feature/second-wind:0|player" to BONUS_ACTION,
            "unarmed-strike|goblin" to ACTION,
            "move" to NOTHING,
            "tactic:dash" to ACTION,
            "tactic:dodge" to ACTION,
            "tactic:disengage" to ACTION,
        ) + GOBLINS.associate { "tactic:study|$it" to ACTION } +
        mapOf(
            "tactic:grapple|goblin" to ACTION,
            "tactic:shove|goblin|prone" to ACTION,
            "tactic:shove|goblin|push" to ACTION,
            "pass" to NOTHING,
        )

private fun spellsOnly(paid: Map<String, List<String>>) = paid.filterKeys { it.startsWith("spell:") }

class TurnCostTest {
    @Test
    fun `each choice of the fighter's turn is paid once and first with the part of the turn it costs`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_FIGHTER))
        val expected = THE_FIGHTERS_TURN

        // When
        val actual = fight.paidForEachChoice()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric's spells are paid with their casting time, and bless's only once its targets are chosen`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_CLERIC))
        val expected = GOBLINS.associate { "spell:srd52:spell/sacred-flame|$it" to ACTION } +
            mapOf(
                "spell:srd52:spell/bless|pick" to NOTHING,
                "spell:srd52:spell/cure-wounds|player" to ACTION,
                "spell:srd52:spell/healing-word|player" to BONUS_ACTION,
            ) + GOBLINS.associate { "spell:srd52:spell/guiding-bolt|$it" to ACTION }

        // When
        val actual = spellsOnly(fight.paidForEachChoice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's spells are paid with the action, and darts chosen one by one and sleep's area only once chosen`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_WIZARD))
        val expected = GOBLINS.associate { "spell:srd52:spell/fire-bolt|$it" to ACTION } +
            GOBLINS.associate { "spell:srd52:spell/ray-of-frost|$it" to ACTION } +
            GOBLINS.associate { "spell:srd52:spell/magic-missile|$it" to ACTION } +
            mapOf(
                "spell:srd52:spell/magic-missile|pick" to NOTHING,
                "spell:srd52:spell/magic-missile|all" to ACTION,
                "spell:srd52:spell/sleep|aim" to NOTHING,
                "spell:srd52:spell/mage-armor|player" to ACTION,
            )

        // When
        val actual = spellsOnly(fight.paidForEachChoice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless cast at the creatures chosen is paid with the action as it is cast`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_CLERIC))
        val expected = ACTION

        // When
        val actual = fight.paidFor(DndFrame.CastAt(PLAYER, BLESS_ID, null, listOf(PLAYER)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile's darts chosen one by one are paid with the action as they fly`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_WIZARD))
        val expected = ACTION

        // When
        val actual = fight.paidFor(DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, null, listOf(GOBLIN, GOBLIN, GOBLIN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep aimed at a square is paid with the action as it is cast`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_WIZARD))
        val expected = ACTION

        // When
        val actual = fight.paidFor(sleepAimedAt(Square(5, 7)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going back from choosing bless's targets pays nothing`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_CLERIC))
        val back = fight.askedBy(choosingTargets(BLESS_ID)).answered(PickTargets.BACK.id)
        val expected = NOTHING

        // When
        val actual = fight.paidFor(back)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `preserve life used on the creatures chosen is paid with the action as it is used`() {
        // Given
        val fight = aFieldFor(theLifeCleric())
        val expected = ACTION

        // When
        val actual = fight.paidFor(preservingLifeOf(listOf(PLAYER)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `standing up spends half the fighter's speed after it stands, on its square`() {
        // Given
        val fight = aFieldFor(thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Prone, by = GOBLIN))))
        val expected = listOf("1:moved 15 of 2")

        // When
        val actual = fight.paidForEachChoice().getValue("tactic:stand")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with no square stands up paying nothing`() {
        // Given
        val fight = aFieldFor(thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Prone, by = GOBLIN)))).withoutSquare(PLAYER)
        val expected = NOTHING

        // When
        val actual = fight.paidForEachChoice().getValue("tactic:stand")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's turn pays nimble escape's disengage with its bonus action and dash and dodge with its action`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_FIGHTER)).atTurnOf(GOBLIN)
        val expected = mapOf(
            "tactic:bonus-disengage" to BONUS_ACTION,
            "tactic:dash" to ACTION,
            "tactic:dodge" to ACTION,
            "pass" to NOTHING,
        )

        // When
        val actual = fight.paidForEachChoice().filterKeys { it.startsWith("tactic:") || it == "pass" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion is paid with the bonus action, and helping a dying ally with the action`() {
        // Given
        val hurt = aHero(SRD_FIGHTER, found = listOf(SrdItems.potionOfHealing)) { it.copy(hp = 3) }
        val fight = aFieldFor(hurt, anAlly(hp = 0) to Square(3, 7))
        val expected = mapOf(
            "item:${SrdItems.potionOfHealing}|player" to BONUS_ACTION,
            "feature:srd52:feature/second-wind:0|player" to BONUS_ACTION,
            "tactic:help|ally" to ACTION,
        )

        // When
        val actual = fight.paidForEachChoice().filterKeys { it.startsWith("item:") || it.startsWith("feature:") || it.startsWith("tactic:help") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `escaping a grapple is paid with the action`() {
        // Given
        val fight = aFieldFor(thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(GOBLIN))))
        val expected = ACTION

        // When
        val actual = fight.paidForEachChoice().filterKeys { it.startsWith("tactic:escape") }.values.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `searching for a goblin that hid is paid with the action`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_FIGHTER), aGoblin(GOBLIN_2, effects = hiding(GOBLIN_2)) to Square(5, 8))
        val expected = ACTION

        // When
        val actual = fight.paidForEachChoice().getValue("tactic:search")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an off-hand attack is paid with the bonus action`() {
        // Given
        val fight = theRogueAfter(listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG)
        val expected = BONUS_ACTION

        // When
        val actual = fight.paidForEachChoice().filterKeys { it.startsWith("tactic:offhand") }.values.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an off-hand attack with nick pays nothing of the turn`() {
        // Given
        val fight = theFighterAfter(listOf("dagger", "dagger"), DAGGER_SWUNG)
        val expected = NOTHING

        // When
        val actual = fight.paidForEachChoice().filterKeys { it.startsWith("tactic:offhand") }.values.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fleeing costs the runner nothing`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_FIGHTER)).thatThePartyMayFlee()
        val expected = NOTHING

        // When
        val actual = fight.paidForEachChoice().getValue("flee")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extending a rage is paid with the bonus action`() {
        // Given
        val fight = aGoblinBesideTheBarbarian(aBarbarian(*raged(103, ActiveEffect.Lasts.UntilCastersTurnEnds).toTypedArray())).inRound(3)
        val expected = BONUS_ACTION

        // When
        val actual = fight.paidForEachChoice().filterKeys { it.startsWith("extend:") }.values.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `paying keeps what follows the choice, the fight looked at and then the rest of the turn`() {
        // Given
        val fight = aFieldFor(thePregen(SRD_FIGHTER))
        val expected = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

        // When
        val actual = THE_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Dodge(TurnChoice.Spending.Action)), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `preserve life pays nothing as it is chosen, before its creatures are`() {
        // Given
        val fight = aFieldFor(theLifeCleric())
        val expected = NOTHING

        // When
        val actual = fight.paidFor(usingPreserveLife())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tactic taken with the bonus action costs the bonus action`() {
        // Given
        val taker = thePregen(SRD_ROGUE)
        val bonus = TurnChoice.Spending.BonusAction
        val choices = listOf(TurnChoice.Dash(30, bonus), TurnChoice.Disengage(bonus), TurnChoice.Dodge(bonus), TurnChoice.Hide(bonus))
        val expected = List(choices.size) { TurnCost.Part(Actor.Budget.Part.BonusAction) }

        // When
        val actual = choices.map { it.cost(taker, SRD_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `passing, a death save, moving, picking up and fleeing cost nothing of the turn`() {
        // Given
        val taker = thePregen(SRD_FIGHTER)
        val choices = listOf(TurnChoice.Pass, TurnChoice.DeathSave, TurnChoice.Move(30), TurnChoice.PickUp(0, srdItem("dagger")), TurnChoice.Flee(1))
        val expected = List(choices.size) { TurnCost.Free }

        // When
        val actual = choices.map { it.cost(taker, SRD_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }
}
