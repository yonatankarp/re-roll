package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test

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

    // Each row told as [toldAt] says, and the stat block left out whole, since an action it prints is.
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
    fun `each key of damage a stat block's attack deals is told`() {
        // Given
        val rows = keys("types", "hurtDie", "vs", "except", "only", "rolledTypes", "tempHp", "shapeShifted")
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
            "afflicted", "dead", "dust", "bloodied", "swimmers", "downed", "reach",
        )
        val expected = rows.toldAt("activation.targeting")

        // When
        val actual = rows.eachRead { key ->
            toldOfASpellCast("cost: [action], targeting: { creatures: 1, range: 120, side: enemy, $key: true }, $A_SPELL_ATTACK")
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
            "option", "hpAtMost", "hpAbove", "endsOnDamage", "endsOn", "saveOnDamage", "endSave", "immuneWith", "gone",
            "repeatSave", "whileTempHp", "endsInLight", "untilIncapacitated", "casterIncapacitated", "studyEnds", "choose",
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
    fun `each key of when and against whom a stat block deals extra damage is told`() {
        // Given
        val rows = keys("ownTurn", "firstRound", "while", "against", "only", "whileCondition", "whileAspect", "targetCondition", "oneDieOf")
        val expected = rows.toldAt("passives.0")

        // When
        val actual = rows.eachRead { key -> aMonsterWithPassive("{ kind: extraDamage, dice: 1d6, when: advantage, $key: true }") }

        // Then
        assertRows(expected, actual)
    }
}

/** A claw's hit as a stat block prints it: +4 to hit for 1d6 Slashing damage. */
private const val A_CLAW_HIT = "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] }"
