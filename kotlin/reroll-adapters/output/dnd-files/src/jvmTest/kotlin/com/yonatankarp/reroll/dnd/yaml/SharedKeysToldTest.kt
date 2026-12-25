package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Each key the content knows of on a piece several readers read (an activation, an amount's rolling, damage, a targeting
// of creatures, a modifier and its effect, a passive modifier, extra damage) is told as not played yet where it is
// written on that piece, never refused as a key nobody knows. Each table lists the piece's keys in full, so a key the
// readers stop knowing of fails its row.
class SharedKeysToldTest {
    // One row a key, named for it.
    private fun keys(vararg keys: String) = keys.associateBy { "$it is told" }

    // Each row's key told alone, at its place under [place].
    private fun Map<String, String>.toldAt(place: String): Map<String, List<NotPlayedYet>> =
        mapValues { (_, key) -> listOf(NotPlayedYet("$place.$key", key)) }

    // Each row told as [toldAt] says, and the stat block told whole besides, since the one action it prints is left out.
    private fun Map<String, String>.toldOnAStatBlockAt(place: String) = toldAt(place).mapValues { (_, told) -> told + NotPlayedYet("", "monster") }

    private fun aMonsterAttackingWith(activation: String) = aMonsterWith("actions: [${anAttack(activation = activation)}]").notPlayed

    private fun aMonsterWithPassive(passive: String) = aMonsterWith("passives: [$passive]").notPlayed

    private fun aFeatureGivingItself(effect: String) = aFeatureWith(
        "activations: [{ cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, effects: [$effect] } }]",
    ).notPlayed

    private val effect = "activations.0.resolution.effects.0"

    @Test
    fun `each key of an activation a stat block's attack writes is told`() {
        // Given
        val rows = keys(
            "trigger", "carrying", "minSlot", "whileIn", "afterAction", "beforeAction", "afterBonusAction", "afterCast",
            "unmoved", "bloodied", "oncePerTurn", "withShield", "weaponDie", "withExtraAttack", "weaponDamage", "emptyHanded",
            "withAttack", "endsAffliction", "oneTarget", "transfers", "keepsHidden", "selfEffects", "alsoSelf", "alsoAllies",
            "dismisses", "teleportAfter", "userEffects", "while", "whileAspect", "outOfCombat", "label", "projectiles",
            "distinct", "minLevel", "afterTargets", "afterUse", "anchor", "growsBy", "siphon", "remark", "area", "areas",
            "shapes", "table",
        )
        val expected = rows.toldOnAStatBlockAt("actions.0.activation")

        // When
        val actual = rows.eachRead { key ->
            aMonsterAttackingWith("{ cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, resolution: $A_CLAW_HIT, $key: true }")
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each way of rolling dice written on a check bonus is told`() {
        // Given
        val rows = keys("dice", "diceCount", "dieSize", "dieAtLeast", "reroll", "rerollOnes", "halfDice", "highest", "explode", "times")
        val expected = rows.toldAt("passives.0.modifier.amount")

        // When
        val actual = rows.eachRead { key ->
            aFeatureWithPassives(
                "{ kind: modifier, modifier: { kind: bonus, to: checks, skill: arcana, amount: { bonus: { base: 1 }, $key: true } } }",
            ).notPlayed
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key of damage a stat block's attack deals is told, besides the types its creature picks from`() {
        // Given
        val rows = keys("hurtDie", "vs", "except", "only", "rolledTypes", "tempHp", "shapeShifted")
        val expected = rows.toldOnAStatBlockAt("actions.0.activation.resolution.damage.0")

        // When
        val actual = rows.eachRead { key ->
            aMonsterAttackingWith(clawResolvedBy(A_CLAW_HIT.replace("type: slashing", "type: slashing, $key: true")))
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key and option of a spell's targeting of creatures is told`() {
        // Given
        val rows = keys(
            "creaturesBy", "creaturesPlus", "creatureTypes", "targetConditions", "diedWithin", "diedWithinRounds", "maxSize",
            "afflicted", "dead", "dust", "bloodied", "swimmers", "downed", "reach", "notGrappledByUser", "inOwnSpace",
        )
        val expected = rows.toldAt("activation.targeting")

        // When
        val actual = rows.eachRead { key ->
            // A creature type is checked wherever it is written, so that key names one; a spell attack limited to it
            // is read as far as the spell, so it spends its slot, as a levelled spell does.
            val value = if (key == "creatureTypes") "[undead]" else "true"
            val cost = if (key == "creatureTypes") "[action, slot]" else "[action]"
            toldOfASpellCast("cost: $cost, targeting: { creatures: 1, range: 120, side: enemy, $key: $value }, $A_SPELL_ATTACK")
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key and option of advantage on the next attack is told`() {
        // Given
        val rows = keys("ability", "conditions", "skills", "with", "magical", "casterOnly", "spellAttacks", "halfMove")
        val expected = rows.toldAt("$effect.modifier")

        // When
        val actual = rows.eachRead { key ->
            aFeatureGivingItself("{ kind: modifier, modifier: { kind: advantage, on: attacks, once: true, $key: true }, duration: { until: turnEnd } }")
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each option of a passive's advantage on a skill is told`() {
        // Given
        val rows = keys("once", "magical", "casterOnly", "spellAttacks", "halfMove")
        val expected = rows.toldAt("passives.0.modifier")

        // When
        val actual = rows.eachRead { key ->
            aFeatureWithPassives("{ kind: modifier, modifier: { kind: advantage, on: checks, skills: [stealth], $key: true } }").notPlayed
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key of a lasting bar on casting spells is told`() {
        // Given
        val rows = keys("speed", "spellFailure", "speedMax")
        val expected = rows.toldAt("$effect.modifier")

        // When
        val actual = rows.eachRead { key ->
            aFeatureGivingItself("{ kind: modifier, modifier: { kind: actionLimit, noSpells: true, $key: true }, duration: { minutes: 1 } }")
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each option of standing still this turn is told`() {
        // Given
        val rows = keys(
            "oneAction", "noActions", "noReactions", "noOpportunityAttacks", "noDisengage", "noDash", "oneAttack", "noSpells",
            "noAttacks", "dodgeOnly", "cantripsOnly", "oneThing",
        )
        val expected = rows.toldAt("$effect.modifier")

        // When
        val actual = rows.eachRead { key ->
            aFeatureGivingItself("{ kind: modifier, modifier: { kind: actionLimit, speed: none, $key: true }, duration: { until: turnEnd } }")
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each other way a lasting modifier ends and each of its options is told`() {
        // Given
        val rows = keys(
            "option", "hpAtMost", "hpAbove", "endsOnDamage", "endsOn", "saveOnDamage", "endSave", "immuneWith", "endsWith",
            "gone", "repeatSave", "whileTempHp", "endsInLight", "untilIncapacitated", "casterIncapacitated", "studyEnds", "choose",
            "pick",
        )
        val expected = rows.toldAt(effect)

        // When
        val actual = rows.eachRead { key ->
            aFeatureGivingItself("{ kind: modifier, modifier: { kind: resistance, damage: fire }, duration: { minutes: 10 }, $key: true }")
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key and option of a stat block's damage resistance is told`() {
        // Given
        val rows = keys("armor", "while", "whileAspect", "bloodied", "concentrating")
        val expected = rows.toldAt("passives.0")

        // When
        val actual = rows.eachRead { key -> aMonsterWithPassive("{ kind: modifier, modifier: { kind: resistance, damage: fire }, $key: true }") }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `an amount that rolls no dice and adds no bonus is refused at its bonus by each reader of one`() {
        // Given
        val rows = mapOf(
            "a passive bonus to checks" to (
                "passives: [{ kind: modifier, modifier: { kind: bonus, to: checks, skill: arcana, amount: { } } }]" to
                    "0.passives.0.modifier.amount.bonus: "
                ),
            "a lasting bonus to the spell save dc" to (
                "activations: [{ cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, effects: [{ kind: modifier, " +
                    "modifier: { kind: bonus, to: spellDc, amount: { } }, duration: { minutes: 1 } }] } }]" to "0.$effect.modifier.amount.bonus: "
                ),
        )
        val expected = rows.mapValues { true }

        // When
        val actual = rows.eachRead { (keys, place) -> toldOfAFeatureWith(keys).any { it.startsWith(place) } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key and option of a lasting bonus to the spell save dc is told`() {
        // Given
        val rows = keys("skill", "tool", "ability", "modes", "armor", "once", "subtract", "melee", "ranged", "weapon", "concentration")
        val expected = rows.toldAt("$effect.modifier")

        // When
        val actual = rows.eachRead { key ->
            aFeatureGivingItself("{ kind: modifier, modifier: { kind: bonus, to: spellDc, amount: { bonus: { base: 1 } }, $key: true }, duration: { minutes: 1 } }")
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key and option of a passive bonus beside its skill and armour is told`() {
        // Given
        val rows = keys("tool", "ability", "modes", "once", "subtract", "melee", "ranged", "weapon", "concentration")
        val expected = rows.toldAt("passives.0.modifier")

        // When
        val actual = rows.eachRead { key ->
            aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: speed, amount: { bonus: { base: 10 } }, $key: true } }").notPlayed
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a passive bonus reads its skill and armour itself`() {
        // Given
        val rows = mapOf(
            "armour on a bonus to armour class" to "{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 1 } }, armor: any } }",
            "a skill on a bonus to checks" to "{ kind: modifier, modifier: { kind: bonus, to: checks, skill: arcana, amount: { bonus: { base: 1 } } } }",
        )
        val expected = rows.mapValues { emptyList<NotPlayedYet>() }

        // When
        val actual = rows.eachRead { passive -> aFeatureWithPassives(passive).notPlayed }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key and option of a spell's bonus is told`() {
        // Given
        val rows = keys("skill", "tool", "ability", "modes", "armor", "once", "subtract", "melee", "ranged", "weapon", "concentration")
        val expected = rows.toldAt("activation.resolution.effects.0.modifier")

        // When
        val actual = rows.eachRead { key ->
            aSpellWith(
                "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], " +
                    "targeting: { creatures: 1, range: 60, side: ally }, resolution: { kind: automatic, effects: [{ kind: modifier, " +
                    "modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 }, $key: true }, duration: { concentration: true, minutes: 1 } }] } }",
            ).notPlayed.drop(1)
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each key of how much a feature's extra damage deals, with what and when is told`() {
        // Given
        val rows = keys(
            "dieSize", "bonus", "with", "type", "types", "ownTurn", "firstRound", "while", "against", "only", "whileCondition",
            "whileAspect", "targetCondition", "oneDieOf",
        )
        val expected = rows.toldAt("passives.0")

        // When
        val actual = rows.eachRead { key ->
            aFeatureWithPassives("{ kind: extraDamage, dice: 1d6, diceCount: sneakAttackD6, when: advantageOrAlly, oncePerTurn: true, $key: true }").notPlayed
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a feature's extra damage tells its keys in one order whatever order they are written in`() {
        // Given
        val keys = listOf(
            "dieSize", "bonus", "with", "type", "types", "ownTurn", "firstRound", "while", "against", "only", "whileCondition",
            "whileAspect", "targetCondition", "oneDieOf",
        )
        val expected = keys.map { NotPlayedYet("passives.0.$it", it) }

        // When
        val actual = aFeatureWithPassives(
            "{ kind: extraDamage, dice: 1d6, diceCount: sneakAttackD6, when: advantageOrAlly, oncePerTurn: true, " +
                keys.reversed().joinToString { "$it: true" } + " }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's extra damage tells its keys in one order whatever order they are written in`() {
        // Given
        val keys = listOf(
            "diceCount", "dieSize", "bonus", "with", "type", "types", "ownTurn", "firstRound", "while", "against", "only",
            "whileCondition", "whileAspect", "targetCondition", "oneDieOf", "oncePerTurn",
        )
        val expected = keys.map { NotPlayedYet("passives.0.$it", it) }

        // When
        val actual = aMonsterWithPassive("{ kind: extraDamage, dice: 1d6, when: advantage, ${keys.reversed().joinToString { "$it: true" }} }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each key of how much, with what, when and against whom a stat block deals extra damage is told`() {
        // Given
        val rows = keys(
            "diceCount", "dieSize", "bonus", "with", "type", "types", "ownTurn", "firstRound", "while", "against", "only",
            "whileCondition", "whileAspect", "targetCondition", "oneDieOf",
        )
        val expected = rows.toldAt("passives.0")

        // When
        val actual = rows.eachRead { key -> aMonsterWithPassive("{ kind: extraDamage, dice: 1d6, when: advantage, $key: true }") }

        // Then
        assertRows(expected, actual)
    }
}

/** A claw's hit as a stat block prints it: +4 to hit for 1d6 Slashing damage. */
private const val A_CLAW_HIT = "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] }"
