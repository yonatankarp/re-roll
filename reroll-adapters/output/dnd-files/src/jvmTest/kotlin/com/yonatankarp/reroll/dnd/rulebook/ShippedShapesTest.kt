package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.system.A_FIGHT
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.dnd.yaml.MonsterEntry
import com.yonatankarp.reroll.dnd.yaml.shipped
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped shape-changers on their first turn, first in the Initiative order on 5,1, the party's fighter beside it on
// 5,2: a lycanthrope whose hybrid shape bites and claws, where its humanoid one only claws, takes it with its Bonus
// Action; every other deals no more in another shape, or shifts only with its action, and does what it did before.

private val MONSTER = ActorId("monster")

private val SHAPE_CHANGERS = listOf(
    "doppelganger", "imp", "mimic", "night-hag", "oni", "quasit", "succubus", "vampire", "werebear", "wereboar", "wererat",
    "weretiger", "werewolf",
)

// The fight with the shipped [monster] on 5,1, its turn, and the fighter on 5,2.
private fun besideTheFighter(monster: String): DndState {
    val standing = listOf(fighter(MONSTER, Actor.Side.Enemy, hp = 50, statBlock = id("srd52:monster/$monster")), fighter(ActorId.PLAYER))
    val combat = Combat(
        A_FIGHT, standing.map { it.id }, 0, 1, placed(10, 10, MONSTER to Square(5, 1), ActorId.PLAYER to Square(5, 2)), openGround(10, 10),
        NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(), plan = FightPlan.NONE,
    )
    return DndState(standing, combat = combat)
}

private fun choice(monster: String): String {
    val state = besideTheFighter(monster)
    return SHIPPED_RULES.policy(requireNotNull(SHIPPED_RULES.nextDecision(state)), state, noDice()).value
}

// The Shape-Shift the rules' policy picks for the shipped [monster] beside the fighter, if it picks one.
private fun shiftOf(monster: String): Monster.SureAction.Does? {
    val place = choice(monster).removePrefix("monster:").substringBefore('|').toIntOrNull()
    return place?.let { shipped<MonsterEntry>("srd52:monster/$monster").monster.sureAction(it)?.does as? Monster.SureAction.Does.ShapeShift }
}

class ShippedShapesTest {
    @Test
    fun `the shipped werewolf beside the fighter takes its hybrid shape`() {
        // Given
        val expected = Monster.SureAction.Does.ShapeShift("hybrid")

        // When
        val actual = shiftOf("werewolf")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the shipped shape-changers beside the fighter only the lycanthropes shift on their first turn, into their hybrid shape`() {
        // Given
        val expected = listOf("werebear", "wererat", "weretiger", "werewolf").associateWith { Monster.SureAction.Does.ShapeShift("hybrid") }

        // When
        val actual = SHAPE_CHANGERS.associateWith(::shiftOf).filterValues { it != null }

        // Then
        assertEquals(expected, actual)
    }
}
