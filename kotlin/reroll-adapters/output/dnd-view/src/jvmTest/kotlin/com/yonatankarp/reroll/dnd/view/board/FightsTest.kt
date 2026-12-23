package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.conditioned
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.anEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Who fights on the board and how each stands, from the run alone: Hollis Brand, an ally and goblins set up by hand,
// and the roadside fight.

/** A fight on open ground with the goblin on 5,4 to go first, Hollis on 5,5 and the ally on 6,5. */
private fun aGoblinFirst(goblin: Actor = aGoblin(), ally: Actor = anAlly()): DndState =
    aFightOn(openGround(10, 10), goblin to Square(5, 4), HOLLIS to Square(5, 5), ally to Square(6, 5))

private fun fightersOf(state: DndState): List<Combat.Fighter> = THE_VIEW.combat(state)?.fighters.orEmpty()

private fun theGoblinIn(state: DndState): Combat.Fighter = fightersOf(state).first { it.id == GOBLIN }

private fun theAllyIn(state: DndState): Combat.Fighter = fightersOf(state).first { it.id == ALLY }

class FightsTest {
    @Test
    fun `no fight shows no board`() {
        // Given
        val expected = null

        // When
        val actual = THE_VIEW.combat(HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight is titled by its round`() {
        // Given
        val expected = "Initiative, round 1"

        // When
        val actual = THE_VIEW.combat(THE_ROADSIDE)?.title

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `everyone fights in the initiative order`() {
        // Given
        val expected = listOf(GOBLIN, ActorId.PLAYER, ALLY)

        // When
        val actual = fightersOf(aGoblinFirst()).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the one whose turn it is is acting`() {
        // Given
        val expected = listOf(true, false, false)

        // When
        val actual = fightersOf(aGoblinFirst()).map { it.acting }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the goblin's turn is over hollis is acting`() {
        // Given
        val expected = listOf(false, true, false)

        // When
        val actual = fightersOf(aGoblinFirst().apply(DndEvent.TurnAdvanced)).map { it.acting }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party fights as allies and the goblin as an enemy`() {
        // Given
        val expected = listOf(Combat.Side.Enemy, Combat.Side.Ally, Combat.Side.Ally)

        // When
        val actual = fightersOf(aGoblinFirst()).map { it.side }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each stands on its square`() {
        // Given
        val expected = listOf(Combat.Square(5, 4), Combat.Square(5, 5), Combat.Square(6, 5))

        // When
        val actual = fightersOf(aGoblinFirst()).map { it.square }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind the wall is left off the board, one in sight is on it`() {
        // Given
        val fight = aFightOn(
            groundOf(THE_ROOM), HOLLIS to Square(1, 0), aGoblin() to Square(9, 1), aGoblin(GOBLIN_2) to Square(3, 1),
            picture = THE_ROOM_CROPPED,
        )
        val expected = listOf(ActorId.PLAYER, GOBLIN_2)

        // When
        val actual = fightersOf(fight).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin looks as hurt as its hit points left say, a dead one down and not dying`() {
        // Given: hit points of the goblin warrior's 10, what the board says of it, its share left and whether it is dying
        val table = listOf(
            10 to Triple(listOf("Unhurt"), 1f, false),
            12 to Triple(listOf("Unhurt"), 1f, false),
            7 to Triple(listOf("Wounded"), 0.7f, false),
            5 to Triple(listOf("Bloodied"), 0.5f, false),
            0 to Triple(listOf("Down", "dead"), 0f, false),
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (hp, _) -> theGoblinIn(aGoblinFirst(aGoblin(hp = hp))).let { Triple(it.details, it.health, it.dying) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally is told by its hit points`() {
        // Given
        val expected = listOf("HP 7 of 12")

        // When
        val actual = theAllyIn(aGoblinFirst(ally = anAlly(hp = 7))).details

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally down with its death saves to make is dying`() {
        // Given
        val expected = Triple(listOf("HP 0 of 12", "dying"), 0f, true)

        // When
        val actual = theAllyIn(aGoblinFirst(ally = anAlly(hp = 0))).let { Triple(it.details, it.health, it.dying) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally down but stable is not dying`() {
        // Given
        val expected = Pair(listOf("HP 0 of 12", "stable"), false)

        // When
        val actual = theAllyIn(aGoblinFirst(ally = anAlly(hp = 0, successes = 3))).let { Pair(it.details, it.dying) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's conditions mark its token in the order it came under them, and are told beside how it looks`() {
        // Given
        val goblin = aGoblin(effects = listOf(conditioned(Condition.Prone), conditioned(Condition.Incapacitated)))
        val expected = Pair(
            listOf(Combat.Condition("Pr", "Prone"), Combat.Condition("In", "Incapacitated")),
            listOf("Unhurt", "prone", "incapacitated"),
        )

        // When
        val actual = theGoblinIn(aGoblinFirst(goblin)).let { Pair(it.conditions, it.details) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each condition marks a token with its own two letters`() {
        // Given: each condition, its mark and its words
        val table = listOf(
            Condition.Blinded to Combat.Condition("Bl", "Blinded"),
            Condition.Charmed to Combat.Condition("Ch", "Charmed"),
            Condition.Deafened to Combat.Condition("De", "Deafened"),
            Condition.Frightened to Combat.Condition("Fr", "Frightened"),
            Condition.Grappled to Combat.Condition("Gr", "Grappled"),
            Condition.Incapacitated to Combat.Condition("In", "Incapacitated"),
            Condition.Invisible to Combat.Condition("Iv", "Invisible"),
            Condition.Paralyzed to Combat.Condition("Pa", "Paralyzed"),
            Condition.Petrified to Combat.Condition("Pe", "Petrified"),
            Condition.Poisoned to Combat.Condition("Po", "Poisoned"),
            Condition.Prone to Combat.Condition("Pr", "Prone"),
            Condition.Restrained to Combat.Condition("Re", "Restrained"),
            Condition.Stunned to Combat.Condition("St", "Stunned"),
            Condition.Unconscious to Combat.Condition("Un", "Unconscious"),
        )
        val expected = table.map { listOf(it.second) }

        // When
        val actual = table.map { (condition, _) -> theGoblinIn(aGoblinFirst(aGoblin(effects = listOf(conditioned(condition))))).conditions }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible goblin is marked apart from an incapacitated one`() {
        // Given
        val expected = listOf(Combat.Condition("Iv", "Invisible"))

        // When
        val actual = theGoblinIn(aGoblinFirst(aGoblin(effects = listOf(conditioned(Condition.Invisible))))).conditions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin holding its breath is told so but under no condition`() {
        // Given
        val goblin = aGoblin(effects = listOf(anEffect("breath", ActiveEffect.What.HoldingBreath)))
        val expected = Pair(emptyList<Combat.Condition>(), listOf("Unhurt", "holding its breath"))

        // When
        val actual = theGoblinIn(aGoblinFirst(goblin)).let { Pair(it.conditions, it.details) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that has suffocated is told so but under no condition`() {
        // Given
        val goblin = aGoblin(effects = listOf(anEffect("suffocation", ActiveEffect.What.Suffocated)))
        val expected = Pair(emptyList<Combat.Condition>(), listOf("Unhurt", "suffocating"))

        // When
        val actual = theGoblinIn(aGoblinFirst(goblin)).let { Pair(it.conditions, it.details) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dodging is told so but under no condition`() {
        // Given
        val goblin = aGoblin(effects = listOf(anEffect("tactic:dodge", ActiveEffect.What.Took(Tactic.Dodge))))
        val expected = Pair(emptyList<Combat.Condition>(), listOf("Unhurt", "dodging"))

        // When
        val actual = theGoblinIn(aGoblinFirst(goblin)).let { Pair(it.conditions, it.details) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin knocked prone twice is marked prone once`() {
        // Given
        val goblin = aGoblin(effects = listOf(conditioned(Condition.Prone), conditioned(Condition.Prone)))
        val expected = listOf(Combat.Condition("Pr", "Prone"))

        // When
        val actual = theGoblinIn(aGoblinFirst(goblin)).conditions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect the sheets tell by where it came from is left off the board`() {
        // Given
        val goblin = aGoblin(effects = listOf(anEffect("srd52:spell/chill-touch", ActiveEffect.What.Changes(Modifier.NoHealing))))
        val expected = listOf("Unhurt")

        // When
        val actual = theGoblinIn(aGoblinFirst(goblin)).details

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin shows its armor class, the party none`() {
        // Given
        val expected = listOf("Armor Class 15", null, null)

        // When
        val actual = fightersOf(aGoblinFirst()).map { it.armour }

        // Then
        assertEquals(expected, actual)
    }
}
