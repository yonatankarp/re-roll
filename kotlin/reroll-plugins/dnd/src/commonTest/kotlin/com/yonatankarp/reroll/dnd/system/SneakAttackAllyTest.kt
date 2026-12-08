package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Sneak Attack without Advantage: an ally of the rogue who is up and not Incapacitated stands within 5 feet of the
// target, and the roll had no Disadvantage. The rogue shoots its shortbow from 5,8 at a goblin on 5,4; 3 on the first
// die, 5 and 6 on the next two.

private val PLAYER = ActorId.PLAYER

/** A hit that dealt Sneak Attack. */
private val SNEAKED = Dealt(listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 12, DamageType.Piercing)), listOf(3, 5, 6))

/** A hit that dealt none. */
private val NOT_SNEAKED = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Piercing)), listOf(3, 5))

/** The rogue's shot at the goblin in [state], with no Advantage unless [edge] says otherwise. */
private fun shotIn(state: DndState, edge: Edge = Edge.None) = sneakingIn(state, SHORTBOW, 3, 5, 6, edge = edge)

/** An ally of the rogue on [square], with [conditions] on it, at [hp]. */
private fun anAllyOn(square: Square, vararg conditions: Condition, hp: Int = 12, id: ActorId = ALLY) =
    fighter(id, hp = hp, effects = conditions.map { given(it, by = GOBLIN) }) to square

private val BESIDE_THE_GOBLIN = Square(5, 5)

private val AWAY = Square(20, 20)

class SneakAttackAllyTest {
    @Test
    fun `an ally beside the target opens a sneak attack`() {
        // Given
        val expected = SNEAKED

        // When
        val actual = shotIn(aGoblinShotAtAmong(anAllyOn(BESIDE_THE_GOBLIN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally diagonally beside the target opens a sneak attack`() {
        // Given
        val expected = SNEAKED

        // When
        val actual = shotIn(aGoblinShotAtAmong(anAllyOn(Square(6, 5))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally two squares from the target opens none`() {
        // Given
        val expected = NOT_SNEAKED

        // When
        val actual = shotIn(aGoblinShotAtAmong(anAllyOn(Square(5, 6))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the target does not make up for disadvantage`() {
        // Given
        val expected = NOT_SNEAKED

        // When
        val actual = shotIn(aGoblinShotAtAmong(anAllyOn(BESIDE_THE_GOBLIN)), Edge.Disadvantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally down at 0 hit points opens none`() {
        // Given
        val expected = NOT_SNEAKED

        // When
        val actual = shotIn(aGoblinShotAtAmong(anAllyOn(BESIDE_THE_GOBLIN, hp = 0)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated ally opens none, whatever incapacitates it`() {
        // Given
        val conditions = listOf(
            Condition.Incapacitated, Condition.Paralyzed, Condition.Petrified, Condition.Stunned, Condition.Unconscious,
        )
        val expected = conditions.map { NOT_SNEAKED }

        // When
        val actual = conditions.map { shotIn(aGoblinShotAtAmong(anAllyOn(BESIDE_THE_GOBLIN, it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone or grappled ally still opens a sneak attack`() {
        // Given
        val conditions = listOf(Condition.Prone, Condition.Grappled)
        val expected = conditions.map { SNEAKED }

        // When
        val actual = conditions.map { shotIn(aGoblinShotAtAmong(anAllyOn(BESIDE_THE_GOBLIN, it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another goblin beside the target is no ally of the rogue`() {
        // Given
        val expected = NOT_SNEAKED

        // When
        val actual = shotIn(aGoblinShotAtAmong(aGoblin(GOBLIN_2) to BESIDE_THE_GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue beside the target is not its own ally`() {
        // Given
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Piercing)), listOf(3, 5))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(), SHORTSWORD, 3, 5, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the target opens it first, in the middle or last among allies away`() {
        // Given: the deciding ally diagonally beside the goblin on 4,3
        val beside = Square(4, 3)
        val fights = listOf(
            aGoblinShotAtAmong(anAllyOn(beside, id = ALLY), anAllyOn(AWAY, id = ALLY_2), anAllyOn(AWAY, id = ALLY_3)),
            aGoblinShotAtAmong(anAllyOn(AWAY, id = ALLY), anAllyOn(beside, id = ALLY_2), anAllyOn(AWAY, id = ALLY_3)),
            aGoblinShotAtAmong(anAllyOn(AWAY, id = ALLY), anAllyOn(AWAY, id = ALLY_2), anAllyOn(beside, id = ALLY_3)),
        )
        val expected = fights.map { SNEAKED }

        // When
        val actual = fights.map { shotIn(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the target but out of the fight opens none`() {
        // Given
        val (ally, square) = anAllyOn(BESIDE_THE_GOBLIN)
        val fight = aGoblinShotAtAmong().withOutsider(ally, square)
        val expected = NOT_SNEAKED

        // When
        val actual = shotIn(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally in the fight with no square counts as beside the target`() {
        // Given
        val fight = aGoblinShotAtAmong(anAllyOn(BESIDE_THE_GOBLIN)).withNoSquareFor(ALLY)
        val expected = SNEAKED

        // When
        val actual = shotIn(fight)

        // Then
        assertEquals(expected, actual)
    }
}

/** The same fight with [actor] still in it and in the order, but on no square. */
private fun DndState.withNoSquareFor(actor: ActorId): DndState {
    val combat = checkNotNull(combat)
    val grid = combat.placement.grid
    val placement = placed(grid.width, grid.height, *(combat.placement.positions - actor).toList().toTypedArray())
    return DndState(
        actors.values.toList(), gold, difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, placement, combat.terrain, combat.options,
            combat.loot, combat.calmRounds, emptyMap(), combat.partyShare, combat.dropped,
        ),
    )
}
