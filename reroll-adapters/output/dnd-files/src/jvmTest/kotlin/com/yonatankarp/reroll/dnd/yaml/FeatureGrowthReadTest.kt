package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import com.yonatankarp.reroll.yaml.system.Found
import com.yonatankarp.reroll.yaml.system.Reads
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature's dice grown by its bearer's level (`perTier`: 5, 11 and 17) or by its levels in one class (`classTiers`).
// The shipped features that grow are not played yet for other reasons, so their growth is read from their files apart,
// and the features here that play are made up.

private const val HEALS = "{ cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d10 } }] } }"

private const val BURNS = "{ cost: [magic], targeting: { creatures: 1, range: 30, side: enemy }, " +
    "resolution: { kind: save, ability: con, dc: { base: 0, add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d6 }, type: necrotic }], onSuccessDamage: half } }"

/** A surge: an activation that neither heals nor deals damage. */
private const val SURGES = "{ cost: [], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: extraAction }] } }"

private fun aStrikeBackOf(dice: String) = "{ cost: [reaction], trigger: { damaged: true }, targeting: { creatures: 1, range: 60, side: enemy }, " +
    "resolution: { kind: automatic, damage: [{ amount: { dice: $dice }, type: thunder }] } }"

private val DRUID = requireNotNull(ContentId.parse("srd52:class/druid"))
private val BARBARIAN = requireNotNull(ContentId.parse("srd52:class/barbarian"))

/** A character of [level], all its levels in [taken]. */
private fun aCharacter(level: Int, taken: ContentId = DRUID) = object : Numbers by ACreature {
    override val level: Int = level

    override fun classLevel(characterClass: ContentId): Int = if (characterClass == taken) level else 0
}

/** The dice each of the feature's activations heals or deals for [creature]. */
private fun FeatureEntry.diceFor(creature: Numbers): List<String?> = activations.map { used ->
    val amount = when (val effect = used.effect) {
        is Feature.Activation.Effect.Heal -> effect.amount
        is Feature.Activation.Effect.SharedHeal -> effect.amount
        is Feature.Activation.Effect.SaveDamage -> effect.damage.amount
        else -> null
    }
    amount.diceFor(creature)
}

private fun Amount?.diceFor(creature: Numbers) = this?.diceFor(creature)?.let { "${it.count}d${it.die.sides}" }

/** What the SRD's file of [features] writes for the feature [id] under [path], read by [reads]. */
private fun <T> shippedPiece(features: String, id: String, vararg path: String, reads: Reads<T>): T {
    val entry = requireNotNull(readYaml(SRD52.resolve("features/$features.yaml").readText()) as? Yaml.Sequence).items
        .filterIsInstance<Yaml.Mapping>().single { (it["id"] as? Yaml.Text)?.text == "srd52:feature/$id" }
    val piece = path.fold<String, Yaml?>(entry) { at, key ->
        when (at) {
            is Yaml.Mapping -> at[key]
            is Yaml.Sequence -> at.items[key.toInt()]
            else -> null
        }
    }
    return requireNotNull(reads(piece, path.joinToString("."), Found()))
}

private val AS_DAMAGED = arrayOf("activations", "0", "resolution", "damage", "0", "amount")

/** The amount grown by every step read for it. */
private fun Amount.grownBy(steps: List<LevelStep>): Amount? =
    steps.fold<LevelStep, Amount?>(this) { amount, step -> step.growth?.let { amount?.growing(it) } }

class FeatureGrowthReadTest {
    @Test
    fun `a dragonborn's breath gains a d10 at character levels 5, 11 and 17`() {
        // Given
        val levels = listOf(4, 5, 10, 11, 16, 17)
        val dice = listOf("1d10", "2d10", "2d10", "3d10", "3d10", "4d10")
        val expected = listOf("black", "blue", "brass", "bronze", "copper", "gold", "green", "red", "silver", "white").associateWith { dice }

        // When
        val actual = expected.mapValues { (dragon, _) ->
            val id = "dragonborn-$dragon-dragon-ancestry"
            val breath = shippedPiece("species", id, *AS_DAMAGED, reads = AMOUNT)
                .grownBy(shippedPiece("species", id, "perTier", reads = PER_TIER))
            levels.map { breath.diceFor(aCharacter(it)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `land's aid harms and heals with a d6 more at druid levels 10 and 14`() {
        // Given
        val levels = listOf(9, 10, 13, 14)
        val dice = listOf("2d6", "3d6", "3d6", "4d6")
        val expected = listOf(dice, dice)

        // When
        val steps = shippedPiece("druid", "land-s-aid", "classTiers", reads = CLASS_TIERS)
        val actual = listOf(AS_DAMAGED, arrayOf("activations", "0", "resolution", "chosen", "0", "amount")).map { path ->
            val amount = shippedPiece("druid", "land-s-aid", *path, reads = AMOUNT).grownBy(steps)
            levels.map { amount.diceFor(aCharacter(it)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `brutal strike deals a d10 more at barbarian level 17, improved or not`() {
        // Given
        val levels = listOf(16, 17)
        val dice = listOf("1d10", "2d10")
        val expected = mapOf("brutal-strike" to dice, "improved-brutal-strike" to dice)

        // When
        val actual = expected.mapValues { (id, _) ->
            val strike = shippedPiece("barbarian", id, *AS_DAMAGED, reads = AMOUNT)
                .grownBy(shippedPiece("barbarian", id, "classTiers", reads = CLASS_TIERS))
            levels.map { strike.diceFor(aCharacter(it, BARBARIAN)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a healing feature that plays grows with its bearer's level and nothing is told`() {
        // Given
        val feature = "perTier: { addDice: 1d10 }, activations: [$HEALS]"
        val expected = emptyList<NotPlayedYet>() to listOf(listOf("1d10"), listOf("2d10"), listOf("2d10"), listOf("3d10"), listOf("3d10"), listOf("4d10"))

        // When
        val actual = aFeatureWith(feature).let { entry -> entry.notPlayed to listOf(4, 5, 10, 11, 16, 17).map { entry.diceFor(aCharacter(it)) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a harming feature that plays grows with its bearer's druid levels alone`() {
        // Given
        val feature = aFeatureWith("classTiers: { class: srd52:class/druid, at: [10, 14], step: { addDice: 1d6 } }, activations: [$BURNS]")
        val expected = mapOf(
            "a level 9 druid" to listOf("2d6"), "a level 10 druid" to listOf("3d6"), "a level 14 druid" to listOf("4d6"),
            "a level 20 barbarian" to listOf("2d6"),
        )

        // When
        val actual = mapOf(
            "a level 9 druid" to aCharacter(9), "a level 10 druid" to aCharacter(10), "a level 14 druid" to aCharacter(14),
            "a level 20 barbarian" to aCharacter(20, BARBARIAN),
        ).mapValues { (_, creature) -> feature.diceFor(creature) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step grows each activation of its die and leaves the others as written`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf("2d10", "2d6", "3d10")

        // When
        val actual = aFeatureWith("perTier: { addDice: 1d10 }, activations: [$HEALS, $BURNS, ${BURNS.replace("2d6", "2d10")}]").let { it.notPlayed to it.diceFor(aCharacter(5)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grown activation keeps its cost, what it spends, the pool it stands in for, its label, its reach and its save`() {
        // Given
        val burn = BURNS.replaceFirst("{ cost: [magic]", "{ label: Burn, insteadOf: calm, cost: [magic, { resource: anger, count: 2 }]")
        val expected = listOf(
            Feature.Activation.Cost.Action, true, listOf(Feature.Activation.Spend(Pool.of("anger"), 2)), Pool.of("calm"), "Burn",
            Feature.Activation.Reach.Foe(30), Ability.Constitution to DamageType.Necrotic,
        ) to listOf("3d6")

        // When
        val actual = aFeatureWith("classTiers: { class: srd52:class/druid, at: [7], step: { addDice: 1d6 } }, activations: [$burn]").let { entry ->
            val grown = entry.activations.single()
            val saved = (grown.effect as? Feature.Activation.Effect.SaveDamage)?.let { it.ability to it.damage.type }
            listOf(grown.cost, grown.magic, grown.spends, grown.insteadOf, grown.label, grown.reaches, saved) to entry.diceFor(aCharacter(7))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing shared out grows with its bearer's level and is shared out still`() {
        // Given
        val shares = "{ cost: [magic], targeting: { creatures: 20, range: 30, side: ally, bloodied: true }, " +
            "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d10 }, divided: true, half: true }] } }"
        val expected = Triple(emptyList<NotPlayedYet>(), true, listOf("2d10"))

        // When
        val actual = aFeatureWith("perTier: { addDice: 1d10 }, activations: [$shares]").let {
            Triple(it.notPlayed, it.activations.single().effect is Feature.Activation.Effect.SharedHeal, it.diceFor(aCharacter(5)))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each step of a list grows the dice`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf("4d10")

        // When
        val actual = aFeatureWith("perTier: [{ addDice: 1d10 }, { addDice: 2d10 }], activations: [$HEALS]").let { it.notPlayed to it.diceFor(aCharacter(5)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice a strike back would take are told, its healing beside it growing`() {
        // Given
        val expected = listOf(NotPlayedYet("perTier", "addDice")) to listOf("2d10")

        // When
        val actual = aFeatureWith("perTier: { addDice: 1d10 }, activations: [$HEALS, ${aStrikeBackOf("1d10")}]")
            .let { it.notPlayed to it.diceFor(aCharacter(5)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice of another die than its strike back's grow the healing beside it, nothing told`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf("2d10")

        // When
        val actual = aFeatureWith("perTier: { addDice: 1d10 }, activations: [$HEALS, ${aStrikeBackOf("1d8")}]")
            .let { it.notPlayed to it.diceFor(aCharacter(5)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `growth of a feature with nothing that heals or harms in play is told whole`() {
        // Given
        val rows = mapOf(
            "an activation the rules do not play" to "{ cost: [magic], targeting: { creatures: 1, range: 30, side: enemy }, " +
                "resolution: { kind: save, ability: con, dc: { base: 0, add: [{ kind: spellSaveDc }] } } }",
            "one more action, which gives no amount" to "{ cost: [], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: extraAction }] } }",
        )
        val expected = rows.mapValues { listOf("perTier", "classTiers") }

        // When
        val actual = rows.eachRead { activation ->
            aFeatureWith("perTier: { addDice: 1d6 }, classTiers: { class: srd52:class/druid, at: [10], step: { addDice: 1d6 } }, activations: [$activation]")
                .notPlayed.map { it.at }.filterNot { it.startsWith("activations") }
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a step no dice take is told at its place and the feature plays without it`() {
        // Given
        val rows = mapOf(
            "dice of another die" to ("perTier: { addDice: 1d4 }" to NotPlayedYet("perTier", "addDice")),
            "dice for one damage of a list" to ("perTier: { addDice: { dice: 1d10, part: 0 } }" to NotPlayedYet("perTier", "addDice")),
            "targets" to ("classTiers: { class: srd52:class/druid, at: [3], step: { addTargets: 1 } }" to NotPlayedYet("classTiers.step", "addTargets")),
            "a flat bonus" to ("classTiers: { class: srd52:class/druid, at: [3], step: { addBonus: 2 } }" to NotPlayedYet("classTiers.step", "addBonus")),
        )
        val expected = rows.mapValues { (_, row) -> listOf(row.second) to listOf("1d10") }

        // When
        val actual = rows.eachRead { (growth, _) -> aFeatureWith("$growth, activations: [$HEALS]").let { it.notPlayed to it.diceFor(aCharacter(20)) } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `class levels that are none, past 20 or written twice are refused`() {
        // Given
        val rows = mapOf("no level" to "[]", "level 0" to "[0]", "level 21" to "[21]", "a level twice" to "[10, 10]")
        val expected = mapOf("no level" to listOf("classTiers.at"), "level 0" to listOf("classTiers.at.0"), "level 21" to listOf("classTiers.at.0"), "a level twice" to listOf("classTiers.at"))

        // When
        val actual = rows.eachRead { at ->
            val found = Found()
            val _ = CLASS_TIERS(readYaml("{ class: 'srd52:class/druid', at: $at, step: { addDice: 1d6 } }"), "classTiers", found)
            found.flaws.map(Flaw::at)
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a step of a list no dice take is told at its place in it and the others grow the dice`() {
        // Given
        val expected = listOf(NotPlayedYet("perTier.1", "addTargets")) to listOf("2d10")

        // When
        val actual = aFeatureWith("perTier: [{ addDice: 1d10 }, { addTargets: 1 }], activations: [$HEALS]").let { it.notPlayed to it.diceFor(aCharacter(5)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature grows by its tier and by its class together`() {
        // Given
        val growth = "perTier: { addDice: 1d10 }, classTiers: { class: srd52:class/druid, at: [10], step: { addDice: 1d10 } }"
        val expected = emptyList<NotPlayedYet>() to listOf("3d10")

        // When
        val actual = aFeatureWith("$growth, activations: [$HEALS]").let { it.notPlayed to it.diceFor(aCharacter(10)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each step of a list taken at class levels grows the dice`() {
        // Given
        val growth = "classTiers: { class: srd52:class/druid, at: [5], step: [{ addDice: 1d10 }, { addDice: 2d10 }] }"
        val expected = emptyList<NotPlayedYet>() to listOf("4d10")

        // When
        val actual = aFeatureWith("$growth, activations: [$HEALS]").let { it.notPlayed to it.diceFor(aCharacter(5)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice the second of two strikes back would take are told`() {
        // Given
        val expected = listOf(NotPlayedYet("perTier", "addDice"))

        // When
        val actual = aFeatureWith("perTier: { addDice: 1d10 }, activations: [$HEALS, ${aStrikeBackOf("1d8")}, ${aStrikeBackOf("1d10")}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice are gained at class level 20, the last there is`() {
        // Given
        val feature = aFeatureWith("classTiers: { class: srd52:class/druid, at: [20], step: { addDice: 1d10 } }, activations: [$HEALS]")
        val expected = mapOf(19 to listOf("1d10"), 20 to listOf("2d10"))

        // When
        val actual = expected.mapValues { (level, _) -> feature.diceFor(aCharacter(level)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing grows beside an activation that neither heals nor harms`() {
        // Given
        val feature = aFeatureWith("perTier: { addDice: 1d10 }, activations: [$SURGES, $HEALS]")
        val expected = emptyList<NotPlayedYet>() to listOf(null, "2d10")

        // When
        val actual = feature.notPlayed to feature.diceFor(aCharacter(5))

        // Then
        assertEquals(expected, actual)
    }
}
