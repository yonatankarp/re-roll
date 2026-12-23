package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's spell attack that throws projectiles (`projectiles` on its activation), as Scorching Ray's rays, plays
// with each one its own attack roll. Any other attack printing projectiles tells them and is left out.

/** A Scorching Ray that costs the action and throws [rays], +8 to hit within 120 feet for 2d6 Fire damage. */
private fun aScorchingRay(rays: String = "3", type: String = "spell") = anAttack(
    "Scorching Ray",
    "{ cost: [action], projectiles: $rays, targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: attack, " +
        "attack: { type: $type, flatBonus: 8 }, damage: [{ amount: { dice: 2d6 }, type: fire }] } }",
)

class MonsterProjectilesReadTest {
    @Test
    fun `a spell attack throwing three rays plays with its three projectiles`() {
        // Given
        val expected = listOf(
            ActionSeen(KnownAction.Id.Printed(0), 8, 120, null, listOf(DamageSeen(DamageType.Fire, listOf(6, 6), 2)), null, spell = true, projectiles = 3),
        ) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${aScorchingRay()}]")
        val actual = seen(read.monster).actions to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon attack printing projectiles tells them and is left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.projectiles", "projectiles"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${aScorchingRay(type = "weapon")}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack throwing no projectiles is refused`() {
        // Given
        val expected = listOf("0.actions.0.activation.projectiles: must be at least 1")

        // When
        val actual = toldOfAMonsterWith("actions: [${aScorchingRay(rays = "0")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's brass and red dragons throw their printed rays`() {
        // Given
        val expected = mapOf(
            "adult-brass-dragon" to listOf(3), "ancient-brass-dragon" to listOf(4),
            "adult-red-dragon" to listOf(3), "ancient-red-dragon" to listOf(4),
        )

        // When
        val actual = expected.keys.associateWith { dragon ->
            shipped<MonsterEntry>("srd52:monster/$dragon").monster.actions.filter { it.name == "Scorching Ray" }.map { it.projectiles }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's adult red dragon casts scorching ray in place of its third rend`() {
        // Given
        val monster = shipped<MonsterEntry>("srd52:monster/adult-red-dragon").monster
        val played = monster.stats().actions.zip(monster.actions) { known, action -> action.name to known.id }.toMap()
        val (rend, ray) = played.getValue("Rend") to played.getValue("Scorching Ray")
        val expected = listOf(rend, rend, ray)

        // When
        val actual = monster.stats().routines?.get(ray)

        // Then
        assertEquals(expected, actual)
    }
}
