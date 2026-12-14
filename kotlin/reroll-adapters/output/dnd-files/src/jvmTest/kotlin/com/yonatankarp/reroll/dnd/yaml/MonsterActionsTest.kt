package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's action plays when it is a plain attack that costs the action; any other is told and left out, and a
// stat block whose actions would play out of their printed places is told whole.
class MonsterActionsTest {
    // The places of the actions a stat block plays, or null where it plays nothing.
    private fun MonsterEntry.playedPlaces() = monster?.stats()?.actions?.map { it.id }

    @Test
    fun `an action that is no attack is told and the attack before it plays`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution", "save")) to listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, $A_ROAR]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action left out before one that plays leaves the stat block told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution", "save"), NotPlayedYet("", "monster")) to null

        // When
        val read = aMonsterWith("actions: [$A_ROAR, $A_CLAW]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack left out after one that plays leaves the stat block told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.onHit", "onHit"), NotPlayedYet("", "monster")) to null

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${anAttack("Trip", TRIP)}]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action that plays among those left out leaves the stat block told whole`() {
        // Given
        val expected = listOf(
            NotPlayedYet("actions.0.activation.resolution", "save"),
            NotPlayedYet("actions.2.activation.resolution", "save"),
            NotPlayedYet("", "monster"),
        ) to null

        // When
        val read = aMonsterWith("actions: [$A_ROAR, $A_CLAW, $A_ROAR]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack left out among other actions left out leaves the stat block told whole`() {
        // Given
        val expected = listOf(
            NotPlayedYet("actions.1.activation.resolution", "save"),
            NotPlayedYet("actions.2.activation.resolution.onHit", "onHit"),
            NotPlayedYet("actions.3.activation.resolution", "save"),
            NotPlayedYet("", "monster"),
        ) to null

        // When
        val read = aMonsterWith("actions: [$A_CLAW, $A_ROAR, ${anAttack("Trip", TRIP)}, $A_ROAR]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block whose every action is left out is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution", "save"), NotPlayedYet("", "monster")) to null

        // When
        val read = aMonsterWith("actions: [$A_ROAR]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack is told by its type`() {
        // Given
        val spell = clawResolvedBy(
            "{ kind: attack, attack: { type: spell, flatBonus: 4 }, damage: [{ amount: { dice: 1d10 }, type: fire }] }",
        )
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.attack.type", "spell"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Fire Bolt", spell)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at two creatures is told by its targeting`() {
        // Given
        val twoFoes = "{ cost: [action], targeting: { creatures: 2, range: 5, side: enemy }, " +
            "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] } }"
        val expected = listOf(NotPlayedYet("actions.0.activation.targeting", "creatures"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Sweep", twoFoes)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at an ally is told by its targeting`() {
        // Given
        val ally = "{ cost: [action], targeting: { creatures: 1, range: 5, side: ally }, " +
            "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] } }"
        val expected = listOf(NotPlayedYet("actions.0.activation.targeting", "targeting"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Shove Aside", ally)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack with a bonus action is told by its cost`() {
        // Given
        val bonusAction = "{ cost: [bonusAction], targeting: { creatures: 1, range: 5, side: enemy }, " +
            "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d4 }, type: piercing }] } }"
        val expected = listOf(NotPlayedYet("actions.0.activation.cost", "cost"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Jab", bonusAction)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack that also spends a use is told by its cost`() {
        // Given
        val spends = "{ cost: [action, { resource: 'day:bite' }], targeting: { creatures: 1, range: 5, side: enemy }, " +
            "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d4 }, type: piercing }] } }"
        val expected = listOf(NotPlayedYet("actions.0.activation.cost", "cost"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Bite", spends)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction is told by the reaction alone`() {
        // Given
        val reaction = "{ cost: [reaction], targeting: { creatures: 1, range: 5, side: enemy }, " +
            "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d4 }, type: piercing }] } }"
        val expected = listOf(NotPlayedYet("actions.0.activation.cost.0", "reaction"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Riposte", reaction)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack that recharges is told and left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.recharge", "recharge"), NotPlayedYet("", "monster")) to null

        // When
        val read = aMonsterWith("actions: [{ name: Claw, recharge: 5, activation: ${clawResolvedBy(CLAW_ATTACK)} }]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack whose bonus is worked out from an ability is told`() {
        // Given
        val computed = clawResolvedBy(
            "{ kind: attack, attack: { type: weapon, ability: str }, damage: [{ amount: { dice: 1d6 }, type: slashing }] }",
        )
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.attack.ability", "ability"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Slam", computed)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack printing no bonus to hit is told`() {
        // Given
        val noBonus = clawResolvedBy("{ kind: attack, attack: { type: weapon }, damage: [{ amount: { dice: 1d6 }, type: slashing }] }")
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.attack", "ability"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Slam", noBonus)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranged attack with a normal range plays out to its range with disadvantage past the normal range`() {
        // Given
        val bow = "{ cost: [action], targeting: { creatures: 1, range: 320, side: enemy }, resolution: { kind: attack, " +
            "attack: { type: weapon, flatBonus: 4, normalRange: 80 }, damage: [{ amount: { dice: 1d8 }, type: piercing }] } }"
        val expected = emptyList<NotPlayedYet>() to listOf(320 to 80)

        // When
        val read = aMonsterWith("actions: [${anAttack("Longbow", bow)}]")
        val actual = read.notPlayed to read.monster?.actions?.map { it.attack.range.feet to it.attack.range.normal }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a normal range as far as the attack reaches is a flaw`() {
        // Given
        val bow = "{ cost: [action], targeting: { creatures: 1, range: 80, side: enemy }, resolution: { kind: attack, " +
            "attack: { type: weapon, flatBonus: 4, normalRange: 80 }, damage: [{ amount: { dice: 1d8 }, type: piercing }] } }"
        val expected = listOf("0.actions.0.activation.resolution.attack.normalRange: must be at most 79")

        // When
        val actual = toldOfAMonsterWith("actions: [${anAttack("Longbow", bow)}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider on a hit once a turn is told and the attack plays without it`() {
        // Given
        val shove = clawResolvedBy(
            "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: bludgeoning }], " +
                "onHitOncePerTurn: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }] }",
        )
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.onHitOncePerTurn", "onHitOncePerTurn")) to
            listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [${anAttack("Slam", shove)}]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider once a turn on an attack left out for another piece leaves it out`() {
        // Given
        val both = clawResolvedBy(
            "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: bludgeoning }], " +
                "onHit: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }], " +
                "onHitOncePerTurn: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }] }",
        )

        // When
        val actual = aMonsterWith("actions: [${anAttack("Slam", both)}]").playedPlaces()

        // Then
        assertEquals(null, actual)
    }
}

// A plain claw's resolution: +4 to hit for 1d6 + 2 Slashing damage.
private const val CLAW_ATTACK =
    "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6, bonus: { base: 2 } }, type: slashing }] }"

// An attack that costs the action, +4 to hit for 1d6 Piercing damage, that knocks the one it hits Prone.
private val TRIP = clawResolvedBy(
    "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: piercing }], " +
        "onHit: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }] }",
)
