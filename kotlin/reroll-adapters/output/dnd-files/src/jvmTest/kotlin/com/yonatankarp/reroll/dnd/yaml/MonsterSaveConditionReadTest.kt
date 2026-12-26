package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save action whose failure gives conditions, as SRD 5.2.1 prints one ("Failure: The target has the
// Frightened condition until the end of the mummy's next turn."): each `applyCondition` plays with the time it lasts,
// a save again and an end on damage; every other piece of it is told and leaves the action out. The made-up Glare
// below, after a Claw at place 0, deals no damage unless a test gives it some.

private fun aGlare(onFail: String, damage: String = "[]") =
    "{ name: Glare, activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: save, " +
        "ability: wis, dc: { base: 13, add: [] }, damage: $damage, onSuccessDamage: none, onFail: [$onFail], onSuccess: [] } } }"

private fun frightened(duration: String, rest: String = "") =
    "{ kind: applyCondition, condition: frightened, duration: $duration, repeatSave: false, endsOnDamage: false$rest }"

private const val POISONED_BY_5 = "{ kind: applyCondition, condition: poisoned, duration: { minutes: 60 }, failBy: 5 }"

private fun readWith(glare: String) = aMonsterWith("actions: [$A_CLAW, $glare]")

private fun afflictsOf(glare: String) = readWith(glare).monster.saveActions[1]?.save?.afflicts

private fun at(key: String) = "actions.1.activation.resolution.$key"

class MonsterSaveConditionReadTest {
    @Test
    fun `each time a condition lasts that the rules play is read`() {
        // Given
        val expected = listOf(
            Monster.Lasting.UntilItsNextTurnStarts, Monster.Lasting.UntilItsNextTurnEnds, Monster.Lasting.UntilTheTargetsNextTurnEnds,
            Monster.Lasting.Minutes(10), Monster.Lasting.Minutes(1, concentration = true),
        )

        // When
        val actual = listOf(
            "{ until: yourNextTurnStart }", "{ until: yourNextTurnEnd }", "{ until: itsNextTurnEnd }", "{ minutes: 10 }",
            "{ concentration: true, minutes: 1 }",
        ).map { afflictsOf(aGlare(frightened(it)))?.single()?.lasts }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition alone plays with nothing told, its save again and its end on damage read`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to
            listOf(Monster.Afflict(Condition.Frightened, Monster.Lasting.Minutes(1), repeats = true, endsOnDamage = true))

        // When
        val glare = aGlare("{ kind: applyCondition, condition: frightened, duration: { minutes: 1 }, repeatSave: true, endsOnDamage: true }")
        val actual = readWith(glare).notPlayed to afflictsOf(glare)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage and two conditions play together, each condition in the order printed`() {
        // Given
        val expected = listOf(Condition.Frightened, Condition.Poisoned) to 1

        // When
        val poisoned = "{ kind: applyCondition, condition: poisoned, duration: { minutes: 1 } }"
        val glare = aGlare("${frightened("{ minutes: 1 }")}, $poisoned", damage = "[{ amount: { dice: 2d6 }, type: psychic }]")
        val save = readWith(glare).monster.saveActions.getValue(1).save
        val actual = save.afflicts.map { it.condition } to save.damage.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece of a condition the rules do not play is told at its place and leaves the save out`() {
        // Given
        val expected = listOf(
            listOf(NotPlayedYet(at("onFail.0.duration"), "duration")),
            listOf(NotPlayedYet(at("onFail.0.duration"), "duration")),
            listOf(NotPlayedYet(at("onFail.0.duration"), "duration")),
            listOf(NotPlayedYet(at("onFail.0.duration"), "duration")),
            listOf(NotPlayedYet(at("onFail.0.secondFailure"), "secondFailure")),
            listOf(NotPlayedYet(at("onFail.0.endsInLight"), "endsInLight")),
            listOf(NotPlayedYet(at("onFail.0.saveOnDamage"), "saveOnDamage")),
            listOf(NotPlayedYet(at("onFail.0.maxSize"), "maxSize")),
            listOf(NotPlayedYet(at("onFail.0.casterIncapacitated"), "casterIncapacitated")),
            listOf(NotPlayedYet(at("onFail.0"), "grappled")),
            listOf(NotPlayedYet(at("onFail"), "onFail")),
            listOf(NotPlayedYet(at("onFail.1"), "forcedMove")),
            listOf(NotPlayedYet(at("onFail"), "onFail")),
            listOf(NotPlayedYet(at("onFail"), "onFail")),
            listOf(NotPlayedYet(at("onFail"), "onFail")),
        )

        // When
        val actual = listOf(
            aGlare(frightened("{ until: itsNextTurnStart }")),
            aGlare(frightened("instantaneous")),
            aGlare(frightened("{ minutes: 1.5 }")),
            aGlare("{ kind: applyCondition, condition: frightened }"),
            aGlare(frightened("{ minutes: 1 }", ", secondFailure: { condition: unconscious }")),
            aGlare(frightened("{ minutes: 1 }", ", endsInLight: true")),
            aGlare(frightened("{ minutes: 1 }", ", saveOnDamage: true")),
            aGlare(frightened("{ minutes: 1 }", ", maxSize: large")),
            aGlare(frightened("{ minutes: 1 }", ", casterIncapacitated: true")),
            aGlare("{ kind: applyCondition, condition: grappled, escapeDc: 13, duration: { minutes: 1 } }"),
            aGlare("${frightened("{ minutes: 1 }")}, ${frightened("{ minutes: 2 }")}"),
            aGlare("${frightened("{ minutes: 1 }")}, { kind: forcedMove, feet: 10, direction: away }"),
            aGlare(frightened("{ minutes: 1 }", ", endsWith: poisoned")),
            aGlare(frightened("{ minutes: 1 }", ", endsWith: frightened")),
            // A tie to a condition given only on a failure by more, so it could be given without it.
            aGlare("$POISONED_BY_5, { kind: applyCondition, condition: unconscious, duration: { minutes: 1 }, endsWith: poisoned }"),
        ).map { glare -> readWith(glare).also { check(it.monster.saveActions.isEmpty()) { "$glare played" } }.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition tied to another on a failure by a margin, ended by damage or a shake, is read as written`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(
            Monster.Afflict(Condition.Poisoned, Monster.Lasting.Minutes(60)),
            Monster.Afflict(
                Condition.Unconscious, Monster.Lasting.Minutes(60), endsOnDamage = true, shaken = true, endsWith = Condition.Poisoned,
                failedBy = 5,
            ),
        )

        // When
        val glare = aGlare(
            "{ kind: applyCondition, condition: poisoned, duration: { minutes: 60 } }, { kind: applyCondition, condition: unconscious, " +
                "duration: { minutes: 60 }, failBy: 5, endsWith: poisoned, endsOnDamage: true, shake: true }",
        )
        val actual = readWith(glare).notPlayed to afflictsOf(glare)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure by less than 1 is refused`() {
        // Given
        val expected = listOf("0.${at("onFail.0.failBy")}: must be at least 1")

        // When
        val actual = toldOfAMonsterWith("actions: [$A_CLAW, ${aGlare(frightened("{ minutes: 1 }", ", failBy: 0"))}]")

        // Then
        assertEquals(expected, actual)
    }
}
