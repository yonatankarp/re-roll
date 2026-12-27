package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's action plays when it is a plain attack, or a save dealing damage alone, that costs the action; any other is told and left out at its
// printed place, so the actions after it keep theirs. A stat block none of whose printed actions plays is told whole too.
class MonsterActionsTest {
    // The places of the actions a stat block plays.
    private fun MonsterEntry.playedPlaces() = monster.stats().actions.map { it.id }

    @Test
    fun `an action that is no attack is told and the attack before it plays`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.onFail.0", "forcedMove")) to listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, $A_ROAR]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action left out before one that plays keeps its place so the attack plays at the second`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.onFail.0", "forcedMove")) to listOf(KnownAction.Id.Printed(1))

        // When
        val read = aMonsterWith("actions: [$A_ROAR, $A_CLAW]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack left out after one that plays is told and the first still plays`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.attack.ability", "ability")) to listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${anAttack("Fire Bolt", FIRE_BOLT)}]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action that plays among those left out plays at its own place`() {
        // Given
        val expected = listOf(
            NotPlayedYet("actions.0.activation.resolution.onFail.0", "forcedMove"),
            NotPlayedYet("actions.2.activation.resolution.onFail.0", "forcedMove"),
        ) to listOf(KnownAction.Id.Printed(1))

        // When
        val read = aMonsterWith("actions: [$A_ROAR, $A_CLAW, $A_ROAR]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attacks that play keep their places around those left out`() {
        // Given
        val expected = listOf(
            NotPlayedYet("actions.1.activation.resolution.onFail.0", "forcedMove"),
            NotPlayedYet("actions.2.activation.resolution.attack.ability", "ability"),
            NotPlayedYet("actions.3.activation.resolution.onFail.0", "forcedMove"),
        ) to listOf(KnownAction.Id.Printed(0), KnownAction.Id.Printed(4))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, $A_ROAR, ${anAttack("Fire Bolt", FIRE_BOLT)}, $A_ROAR, $A_CLAW]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block whose every action is left out plays with none and is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.onFail.0", "forcedMove"), NotPlayedYet("", "monster")) to emptyList<KnownAction.Id>()

        // When
        val read = aMonsterWith("actions: [$A_ROAR]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack worked out from an ability is told by it`() {
        // Given
        val spell = clawResolvedBy("{ kind: attack, attack: { type: spell, ability: int }, damage: [{ amount: { dice: 1d10 }, type: fire }] }")
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.attack.ability", "ability"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Fire Bolt", spell)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at up to two foes plays at one of them within its reach`() {
        // Given
        val twoFoes = "{ cost: [action], targeting: { creatures: 2, range: 5, side: enemy }, " +
            "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] } }"
        val expected = emptyList<NotPlayedYet>() to listOf(5)

        // When
        val actual = aMonsterWith("actions: [${anAttack("Sweep", twoFoes)}]").let { entry ->
            entry.notPlayed to entry.monster.actions.map { it.attack.range.feet }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack leaping from its first foe is told by its within, which only a save action reads`() {
        // Given
        val leaping = "{ cost: [action], targeting: { creatures: 2, range: 5, side: enemy, within: 10 }, " +
            "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] } }"
        val expected = listOf(NotPlayedYet("actions.0.activation.targeting.within", "within"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Sweep", leaping)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at two allies is told by its creatures`() {
        // Given
        val twoAllies = "{ cost: [action], targeting: { creatures: 2, range: 5, side: ally }, " +
            "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] } }"
        val expected = listOf(NotPlayedYet("actions.0.activation.targeting", "creatures"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Sweep", twoAllies)}]").notPlayed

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
    fun `an attack that recharges with no pool to count its use in is told and left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.recharge", "recharge"), NotPlayedYet("", "monster")) to emptyList<KnownAction.Id>()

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
        val actual = read.notPlayed to read.monster.actions.map { it.attack.range.feet to it.attack.range.normal }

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
    fun `keeping its riders on one creature at a time is left off with them`() {
        // Given
        val grab = "{ cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, oneTarget: true, resolution: " +
            TRIP_ATTACK_ALONE.dropLast(2) + ", onHit: [{ kind: applyCondition, condition: grappled, duration: { minutes: 1 } }] } }"
        val expected = listOf(
            NotPlayedYet("actions.0.activation.resolution.onHit", "onHit"),
            NotPlayedYet("actions.0.activation.oneTarget", "oneTarget"),
        ) to listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [${anAttack("Pincer", grab)}]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping an attack with no riders on one creature at a time leaves it out`() {
        // Given
        val grab = "{ cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, oneTarget: true, resolution: $TRIP_ATTACK_ALONE }"

        // When
        val actual = aMonsterWith("actions: [${anAttack("Pincer", grab)}]").playedPlaces()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a rider on an attack left out for another piece leaves it out`() {
        // Given
        val both = clawResolvedBy(
            "{ kind: attack, attack: { type: spell, ability: int }, damage: [{ amount: { dice: 1d6 }, type: bludgeoning }], " +
                "onHit: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }], " +
                "onHitOncePerTurn: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }] }",
        )

        // When
        val actual = aMonsterWith("actions: [${anAttack("Slam", both)}]").playedPlaces()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `an attack whose hit knocks prone plays without it and is told the rider`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.onHit", "onHit")) to
            listOf(KnownAction.Id.Printed(0), KnownAction.Id.Printed(1))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${anAttack("Trip", TRIP)}]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack plays with a rider left off as it plays with none`() {
        // Given
        val expected = aMonsterWith("actions: [${anAttack("Trip", clawResolvedBy(TRIP_ATTACK_ALONE))}]").monster.let(::seen)

        // When
        val actual = aMonsterWith("actions: [${anAttack("Trip", TRIP)}]").monster.let(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each rider on a hit or a miss is told and the attack plays without it`() {
        // Given
        val riders = mapOf(
            "onHit" to "onHit: [{ kind: applyCondition, condition: grappled, maxSize: large }]",
            "onMiss" to "onMiss: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }]",
            "onHitSave" to "onHitSave: { ability: con, dc: { base: 12 }, onFail: [{ kind: applyCondition, condition: poisoned, duration: { minutes: 1 } }] }",
            "onHitOncePerTurn" to "onHitOncePerTurn: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }]",
            "drain" to "drain: { resource: 'day:bite' }",
            "missDamage" to "missDamage: half",
            "burst" to "burst: { radius: 5, ability: dex, dc: { base: 12 }, damage: [{ amount: { dice: 2d6 }, type: cold }] }",
            "natural20" to "natural20: { damage: [{ amount: { dice: 1d6 }, type: slashing }] }",
            "breaksConcentration" to "breaksConcentration: true",
            "vs" to "vs: { creatureTypes: [construct], bonus: 3 }",
            "leap" to "leap: { feet: 30 }",
        )
        val expected = riders.mapValues { (key, _) ->
            listOf(NotPlayedYet("actions.0.activation.resolution.$key", key)) to listOf(KnownAction.Id.Printed(0))
        }

        // When
        val actual = riders.mapValues { (_, rider) ->
            val read = aMonsterWith("actions: [${anAttack("Claw", clawResolvedBy(CLAW_ATTACK.dropLast(2) + ", $rider }"))}]")
            read.notPlayed to read.playedPlaces()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on a sworn enemy is told and left out`() {
        // Given
        val sworn = clawResolvedBy(CLAW_ATTACK.dropLast(2) + ", sworn: { item: 'a:item/oathbow' } }")
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.sworn", "sworn"), NotPlayedYet("", "monster")) to emptyList<KnownAction.Id>()

        // When
        val read = aMonsterWith("actions: [${anAttack("Oathbow", sworn)}]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }
}

// A plain claw's resolution: +4 to hit for 1d6 + 2 Slashing damage.
private const val CLAW_ATTACK =
    "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6, bonus: { base: 2 } }, type: slashing }] }"

// An attack's resolution, +4 to hit for 1d6 Piercing damage, with nothing on a hit.
private const val TRIP_ATTACK_ALONE = "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: piercing }] }"

// An attack that costs the action, +4 to hit for 1d6 Piercing damage, that knocks the one it hits Prone.
private val TRIP = clawResolvedBy(
    TRIP_ATTACK_ALONE.dropLast(2) + ", onHit: [{ kind: applyCondition, condition: prone, duration: { minutes: 1 } }] }",
)

// A spell attack that costs the action, its bonus worked out from Intelligence, for 1d10 Fire damage, which the rules
// do not play yet.
private val FIRE_BOLT = clawResolvedBy("{ kind: attack, attack: { type: spell, ability: int }, damage: [{ amount: { dice: 1d10 }, type: fire }] }")
