package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Monster.Save.Rider.Hampers
import com.yonatankarp.reroll.dnd.monster.Monster.Save.Rider.Hampers.Hindrance
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What hampers a creature that failed a stat block's save, and the saves a stat block forces with its Bonus Action, as
// SRD 5.2.1 prints them: the copper dragons' Slowing Breath and the pirate captain's charm. The dretch's Fetid Cloud and the
// cloaker's Moan wait on their emanation. Whatever of them the rules do not play is told and leaves the action out.

private const val FRIGHTENED = "{ kind: applyCondition, condition: frightened, duration: { until: yourNextTurnEnd } }"
private const val POISONED = "{ kind: applyCondition, condition: poisoned, duration: { until: itsNextTurnEnd } }"
private const val POISONED_BY_FIVE = "{ kind: applyCondition, condition: poisoned, duration: { until: itsNextTurnEnd }, failBy: 5 }"
private const val POISONED_IF_SMALL = "{ kind: applyCondition, condition: poisoned, duration: { until: itsNextTurnEnd }, maxSize: small }"
private const val POISONED_WHILE_FRIGHTENED =
    "$FRIGHTENED, { kind: applyCondition, condition: poisoned, duration: { until: itsNextTurnEnd }, endsWith: frightened }"
private const val POISONED_THEN_ASLEEP =
    "{ kind: applyCondition, condition: poisoned, duration: { until: itsNextTurnEnd }, repeatSave: true, " +
        "secondFailure: { condition: unconscious, duration: { minutes: 1 } } }"

private fun aSave(onFail: String, cost: String = "action", damage: String = "[]") =
    "{ name: Breath, activation: { cost: [$cost], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: save, " +
        "ability: con, dc: { base: 13, add: [] }, damage: $damage, onSuccessDamage: none, onFail: [$onFail], onSuccess: [] } } }"

private fun hampering(limits: String, until: String = "itsNextTurnEnd", rest: String = "") =
    "{ kind: modifier, modifier: { kind: actionLimit, $limits }, duration: { until: $until }$rest }"

private fun readWith(save: String) = aMonsterWith("actions: [$A_CLAW, $save]")

private fun toldOf(save: String): List<NotPlayedYet> = readWith(save).notPlayed

private fun told(at: String, kind: String) = listOf(NotPlayedYet("actions.1.activation.$at", kind))

/** The action called [action] of the shipped stat block [name], where it plays as a save. */
private fun shippedSave(name: String, action: String): Monster.SaveAction? =
    shipped<MonsterEntry>("srd52:monster/$name").monster.saveActions.values.find { it.name == action }

class MonsterHamperReadTest {
    @Test
    fun `a copper dragon's breath leaves no reactions, one action or bonus action and half the speed`() {
        // Given
        val expected = List(4) { listOf(Hampers(setOf(Hindrance.NoReactions, Hindrance.OneActionOrBonusAction, Hindrance.HalfSpeed))) }

        // When
        val actual = listOf("copper-dragon-wyrmling", "young-copper-dragon", "adult-copper-dragon", "ancient-copper-dragon")
            .map { shippedSave(it, "Slowing Breath")?.save?.riders }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure that poisons for a turn, and hampers while it does, plays both`() {
        // Given
        val expected = listOf(Monster.Afflict(Condition.Poisoned, Monster.Lasting.UntilTheTargetsNextTurnEnds)) to
            listOf(Hampers(setOf(Hindrance.NoReactions, Hindrance.OneActionOrBonusAction), endsWith = Condition.Poisoned))

        // When
        val actual = readWith(aSave("$POISONED, ${hampering("noReactions: true, oneAction: true", rest = ", endsWith: poisoned")}"))
            .monster.saveActions.values.single().save.let { it.afflicts to it.riders }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pirate captain's charm costs a bonus action, a copper dragon's breath an action`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf("pirate-captain" to "Captain\u2019s Charm", "young-copper-dragon" to "Slowing Breath")
            .map { (name, action) -> shippedSave(name, action)?.bonusAction }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gaze that petrifies, a nimbus that damages and a charm of an hour stay told as bonus actions`() {
        // Given
        val expected = List(4) { null }

        // When
        val actual = listOf("basilisk" to "Petrifying Gaze", "medusa" to "Petrifying Gaze", "nalfeshnee" to "Horror Nimbus", "vampire" to "Charm Person")
            .map { (name, action) -> shippedSave(name, action) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus action's save is told by its cost where it damages, lasts for minutes or worsens`() {
        // Given
        val expected = List(4) { told("cost", "cost") }

        // When
        val actual = listOf(
            aSave(FRIGHTENED, cost = "bonusAction", damage = "[{ amount: { dice: 2d6 }, type: psychic }]"),
            aSave("{ kind: applyCondition, condition: charmed, duration: { minutes: 60 } }", cost = "bonusAction"),
            aSave(
                "{ kind: applyCondition, condition: restrained, duration: { until: itsNextTurnEnd }, repeatSave: true, " +
                    "secondFailure: { condition: petrified, duration: { minutes: 1 } } }",
                cost = "bonusAction",
            ),
            aSave("{ kind: applyCondition, condition: frightened, duration: { until: itsNextTurnEnd }, endsOnDamage: true }", cost = "bonusAction"),
        ).map(::toldOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a limit, a time or an end beside those that play is told`() {
        // Given
        val expected = listOf(
            told("resolution.onFail.0.modifier.speed", "none"),
            told("resolution.onFail.0.modifier.oneAttack", "oneAttack"),
            told("resolution.onFail.0.modifier.spellFailure", "spellFailure"),
            told("resolution.onFail.0.duration", "duration"),
            told("resolution.onFail.0.repeatSave", "repeatSave"),
        )

        // When
        val actual = listOf(
            hampering("noReactions: true, speed: none"), hampering("noReactions: true, oneAttack: true"),
            hampering("noReactions: true, spellFailure: 25"), hampering("noReactions: true", until = "yourNextTurnEnd"),
            hampering("noReactions: true", rest = ", repeatSave: true"),
        ).map { toldOf(aSave(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a limit that ends with a condition not every failure gives, that worsens or that ends with another is told`() {
        // Given
        val tied = hampering("noReactions: true", rest = ", endsWith: poisoned")
        val expected = List(5) { told("resolution.onFail", "onFail") }

        // When
        val actual = listOf(FRIGHTENED, POISONED_BY_FIVE, POISONED_IF_SMALL, POISONED_WHILE_FRIGHTENED, POISONED_THEN_ASLEEP)
            .map { toldOf(aSave("$it, $tied")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a limit beside another thing the save leaves is told`() {
        // Given
        val limit = hampering("noReactions: true")
        val expected = List(2) { told("resolution.onFail", "onFail") }

        // When
        val actual = listOf(
            aSave("$FRIGHTENED, $limit"),
            aSave("{ kind: drainMaxHp }, $limit", damage = "[{ amount: { dice: 2d6 }, type: necrotic }]"),
        ).map(::toldOf)

        // Then
        assertEquals(expected, actual)
    }
}
