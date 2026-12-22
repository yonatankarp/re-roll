package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Rampage
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Rampage: a Bonus Action spending a use of a pool, set off right after the monster deals damage to a
// creature already Bloodied (`trigger: { afterDamage: alreadyBloodied }`), that moves it up to half its Speed and makes
// the attack it names. It keeps its place among the actions, and the attack it names is known by its own place.

/** A Rampage making [makes], with [keys] beside its name and [cost] for its cost. */
private fun aRampage(makes: String = "Claw", keys: String = "perDay: 1,", cost: String = "[bonusAction, { resource: 'day:rampage' }]") =
    "{ name: Rampage, $keys activation: { cost: $cost, trigger: { afterDamage: alreadyBloodied }, targeting: { self: true }, " +
        "resolution: { kind: rampage, move: halfSpeed, makes: $makes } } }"

private val RAMPAGES = Pool.of("day:rampage")

class MonsterRampageReadTest {
    @Test
    fun `a Rampage is read with its uses a day and the place of the attack it makes, telling nothing`() {
        // Given
        val expected = Rampage(Monster.Action.Uses.PerDay(RAMPAGES, 1), 1) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [$A_BITE, $A_CLAW, ${aRampage()}]")
        val actual = read.monster.rampage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage printing no uses a day is used once`() {
        // Given
        val expected = Rampage(Monster.Action.Uses.PerDay(RAMPAGES, 1), 1)

        // When
        val actual = aMonsterWith("actions: [${aRampage(keys = "")}, $A_CLAW]").monster.rampage

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage printing two uses a day is used twice`() {
        // Given
        val expected = Rampage(Monster.Action.Uses.PerDay(RAMPAGES, 2), 1)

        // When
        val actual = aMonsterWith("actions: [${aRampage(keys = "perDay: 2,")}, $A_CLAW]").monster.rampage

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage keeps its place, so the attacks after it are known by theirs`() {
        // Given
        val expected = listOf("Claw") to 1

        // When
        val monster = aMonsterWith("actions: [${aRampage()}, $A_CLAW]").monster
        val actual = monster.actions.map { it.name } to monster.rampage?.attack

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage naming no attack the stat block plays is told and plays no Rampage`() {
        // Given
        val expected = null to listOf(NotPlayedYet("actions.1.activation.resolution.makes", "makes"))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aRampage(makes = "Gore")}]")
        val actual = read.monster.rampage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage naming an attack of limited use is told`() {
        // Given
        val limited = "{ name: Bite, perDay: 1, activation: { cost: [action, { resource: 'day:bite' }], " +
            "targeting: { creatures: 1, range: 5, side: enemy }, resolution: { kind: attack, attack: { type: weapon, flatBonus: 5 }, " +
            "damage: [{ amount: { dice: 2d4 }, type: piercing }] } } }"
        val expected = null to listOf(NotPlayedYet("actions.1.activation.resolution.makes", "makes"))

        // When
        val read = aMonsterWith("actions: [$limited, ${aRampage(makes = "Bite")}]")
        val actual = read.monster.rampage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage costing the action is told by its cost`() {
        // Given
        val expected = null to listOf(NotPlayedYet("actions.1.activation.cost", "cost"))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aRampage(cost = "[action, { resource: 'day:rampage' }]")}]")
        val actual = read.monster.rampage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage spending no use of a pool is told by its cost`() {
        // Given
        val expected = null to listOf(NotPlayedYet("actions.1.activation.cost", "cost"))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aRampage(cost = "[bonusAction]")}]")
        val actual = read.monster.rampage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage spending uses of two pools is told by its cost`() {
        // Given
        val cost = "[bonusAction, { resource: 'day:rampage' }, { resource: 'day:fury' }]"
        val expected = null to listOf(NotPlayedYet("actions.1.activation.cost", "cost"))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aRampage(cost = cost)}]")
        val actual = read.monster.rampage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage that recharges is told by its recharge`() {
        // Given
        val expected = null to listOf(NotPlayedYet("actions.1.recharge", "recharge"))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aRampage(keys = "recharge: 5,")}]")
        val actual = read.monster.rampage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second Rampage is told and the first plays`() {
        // Given
        val expected = Rampage(Monster.Action.Uses.PerDay(RAMPAGES, 1), 0) to listOf(NotPlayedYet("actions.2", "rampage"))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aRampage()}, ${aRampage()}]")
        val actual = read.monster.rampage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move other than half its Speed is refused`() {
        // Given
        val rampage = aRampage().replace("halfSpeed", "fullSpeed")
        val expected = listOf("0.actions.1.activation.resolution.move")

        // When
        val actual = toldOfAMonsterWith("actions: [$A_CLAW, $rampage]").map { it.substringBefore(":") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage targeting other than the monster itself is refused`() {
        // Given
        val rampage = aRampage().replace("self: true", "self: false")
        val expected = listOf("0.actions.1.activation.targeting.self")

        // When
        val actual = toldOfAMonsterWith("actions: [$A_CLAW, $rampage]").map { it.substringBefore(":") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage writing no targeting is refused`() {
        // Given
        val rampage = aRampage().replace("targeting: { self: true }, ", "")
        val expected = listOf("0.actions.1.activation.targeting")

        // When
        val actual = toldOfAMonsterWith("actions: [$A_CLAW, $rampage]").map { it.substringBefore(":") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage set off by a kill is told, left out at its place, and the rest of the stat block plays`() {
        // Given
        val rampage = aRampage(keys = "").replace("afterDamage: alreadyBloodied", "afterKill: melee")
        val expected = Triple(null, listOf(NotPlayedYet("actions.0.activation.trigger.afterKill", "afterKill")), listOf(KnownAction.Id.Printed(1)))

        // When
        val read = aMonsterWith("actions: [$rampage, $A_CLAW]")
        val actual = Triple(read.monster.rampage, read.notPlayed, read.monster.stats().actions.map { it.id })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's gnoll warrior and giant hyena rampage with their Rend and Bite, once a day`() {
        // Given
        val expected = mapOf(
            "gnoll-warrior" to Rampage(Monster.Action.Uses.PerDay(RAMPAGES, 1), 0),
            "giant-hyena" to Rampage(Monster.Action.Uses.PerDay(RAMPAGES, 1), 0),
        )

        // When
        val actual = expected.keys.associateWith { shipped<MonsterEntry>("srd52:monster/$it").monster.rampage }

        // Then
        assertEquals(expected, actual)
    }
}
