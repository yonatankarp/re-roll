package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

// What a spell writes before its own keys in these probes: a name, a school, classes and its words, a level and no duration.
private const val A_PROBED_SPELL = "name: X, school: evocation, classes: ['srd52:class/wizard'], castingTime: Action, " +
    "range: 60 feet, components: V, text: T, automation: full, level: 1, duration: instantaneous"

/**
 * The kinds of [known] that some place reading them plays: each kind is written at each of [places], one entry of the
 * adventure a's [file] for each, with a key no kind has. A kind played there is read by its keys, which refuses that
 * key or tells it at itself; a kind not played there is told whole and left unread, so its entry is not refused.
 */
private fun played(known: Set<String>, file: String, vararg places: (place: Int, kind: String) -> String): Set<String> {
    val probes = places.flatMap { place -> known.map { kind -> kind to place } }
    val written = probes.mapIndexed { at, (kind, place) -> place(at, "{ kind: $kind, notAKey: 1 }") }
    val refused = toldOf(file, *written.toTypedArray()).map { it.substringBefore('.').toInt() }.toSet()
    val kept = written.indices.filterNot { it in refused }
    val toldAtTheKey = notPlayedOf(file, kept.map { written[it] }).filter { it.piece == "notAKey" }.map { kept[it.at.substringBefore('.').toInt()] }
    return (refused + toldAtTheKey).map { probes[it].first }.toSet()
}

// What the adventure a's [file] of [items], none refused, is told as not played yet.
private fun notPlayedOf(file: String, items: List<String>): List<Content.NotPlayed> =
    when (val read = aShelf(mapOf(file to items.joinToString("") { "- $it\n" })).content()) {
        is Content.Read -> read.notPlayed
        is Content.Refused -> error("Refused: ${read.issues}")
    }

private fun aFeature(at: Int, passive: String) =
    "{ id: 'a:feature/p$at', name: X, text: T, automation: full, passives: [$passive] }"

private fun aMonster(at: Int, passive: String) =
    aStatBlock("passives: [$passive]").replace("'a:monster/x'", "'a:monster/p$at'")

private fun aSpell(at: Int, activation: String) = "{ id: 'a:spell/p$at', $A_PROBED_SPELL, activation: { $activation } }"

/** A stat block whose one action, taking its action, does the [effect] to itself, as a Shape-Shift does. */
private fun aMonsterDoing(at: Int, effect: String) = aStatBlock(
    "actions: [{ name: P, activation: { cost: [action], targeting: { self: true }, resolution: { kind: automatic, damage: [], effects: [$effect] } } }]",
).replace("'a:monster/x'", "'a:monster/p$at'")

private fun aModifier(modifier: String) = "{ kind: modifier, modifier: $modifier }"

/** A spell whose casting gives its caster the [modifier] until the start of its next turn. */
private fun aSpellGiving(at: Int, modifier: String) = aSpell(
    at,
    "cost: [action, slot], targeting: { self: true }, resolution: { kind: automatic, effects: " +
        "[{ kind: modifier, modifier: $modifier, duration: { until: yourNextTurnStart } }] }",
)

/** A spell attack whose hit leaves the [modifier] on the foe until the end of the caster's next turn. */
private fun aSpellHitLeaving(at: Int, modifier: String) = aSpell(
    at,
    "cost: [action, slot], $ONE_FOE, resolution: { kind: attack, attack: { type: spell }, " +
        "damage: [{ amount: { dice: 1d10 }, type: fire }], onHit: [{ kind: modifier, modifier: $modifier, duration: { until: yourNextTurnEnd } }] }",
)

/** A damaging save spell whose failure leaves the [modifier] on the foe until the end of its next turn. */
private fun aSpellFailureLeaving(at: Int, modifier: String) = aSpell(
    at,
    "cost: [action, slot], $ONE_FOE, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, " +
        "damage: [{ amount: { dice: 1d6 }, type: psychic }], onSuccessDamage: none, " +
        "onFail: [{ kind: modifier, duration: { until: itsNextTurnEnd }, modifier: $modifier }] }",
)

/** A save spell whose failure gives the foe the command to halt, the [modifier] until the end of its next turn. */
private fun aSpellCommandingWith(at: Int, modifier: String) = aSpell(
    at,
    "cost: [action, slot], $ONE_FOE, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, " +
        "onFail: [{ kind: modifier, modifier: $modifier, duration: { until: itsNextTurnEnd }, option: Halt }] }",
)

// How many of the kinds of passive and of modifier the content knows of the rules play, wherever they read one. These
// numbers only go up: a kind played raises its count here.
class PlayedKindsTest {
    @Test
    fun `the rules play 33 of the 262 kinds of passive`() {
        // Given: saveAdvantage, evasion and a stat block's magicResistance and packTactics play; an aura plays only as a bonus to saves, so a key no kind has leaves it told
        val expected = 33 to 262

        // When
        val passives = KnownKinds.passives
        val actual = (played(passives, "features/f.yaml", ::aFeature) + played(passives, "monsters/m.yaml", ::aMonster))
            .size to passives.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules play 15 of the 104 kinds of modifier`() {
        // Given
        val expected = 15 to 104

        // When
        val modifiers = KnownKinds.modifiers
        val actual = (
            played(modifiers, "features/f.yaml", { at, modifier -> aFeature(at, aModifier(modifier)) }) +
                played(modifiers, "monsters/m.yaml", { at, modifier -> aMonster(at, aModifier(modifier)) }) +
                played(modifiers, "spells/s.yaml", ::aSpellGiving, ::aSpellHitLeaving, ::aSpellFailureLeaving, ::aSpellCommandingWith)
            ).size to modifiers.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's action that lands with no roll plays 5 of the 97 kinds of effect`() {
        // Given: a heal, a condition given, a pull, a Redirect Attack's redirect and a Shape-Shift
        val expected = 5 to 97

        // When
        val effects = KnownKinds.effects
        val actual = played(effects, "monsters/m.yaml", ::aMonsterDoing).size to effects.size

        // Then
        assertEquals(expected, actual)
    }
}
