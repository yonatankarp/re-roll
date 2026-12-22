package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a spell strikes only creatures its caster can see, read from its rules text: a sentence that names the
// creatures or targets it aims at as ones "you can see". A point or a space seen, or a spell aimed at an area, is not.

private const val A_FOES_SAVE =
    "cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }"

private const val A_SPHERES_SAVE =
    "cost: [action, slot], targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true }, " +
        "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }] }"

/** A level 1 spell lasting no time whose rules text is [text], cast as [activation] says. */
private fun aSpellSaying(text: String, activation: String = A_FOES_SAVE): SpellEntry = readOf(
    "spells/s.yaml", "a:spell/x",
    "{ id: 'a:spell/x', name: X, school: evocation, classes: ['srd52:class/wizard'], castingTime: Action, " +
        "range: 60 feet, components: V, text: '$text', automation: full, level: 1, duration: instantaneous, " +
        "activation: { $activation } }",
)

class SeenTargetsReadTest {
    @Test
    fun `a spell at creatures strikes only those its caster sees when its text names them as ones you can see`() {
        // Given
        val rows = mapOf(
            "a creature you can see" to ("A spark leaps at a creature you can see within range." to true),
            "a target you can see" to ("A bolt strikes a target that you can see within range." to true),
            "any of your choice that you can see" to ("Any three of your choice that you can see within range save." to true),
            "a humanoid you can see, its kind capitalised" to ("One Humanoid you can see within range saves." to true),
            "an object you can see, as heat on worn metal" to ("Pick an object that you can see within range." to true),
            "a point you can see is not a creature" to ("Light bursts from a point you can see. Creatures in it save." to false),
            "a creature in one sentence and seeing in the next" to ("A creature within range saves. You can see the glow." to false),
            "a creature that can see something, not one you can see" to ("Each creature that can see the light saves." to false),
            "nothing said of sight" to ("A spark leaps at a creature within range." to false),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> aSpellSaying(row.first).spell?.seen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell aimed at an area strikes those inside it seen or not`() {
        // Given
        val text = "Fire fills a sphere round a point. Whenever a creature you can see enters it, it burns."
        val expected = false

        // When
        val actual = aSpellSaying(text, A_SPHERES_SAVE).spell?.seen

        // Then
        assertEquals(expected, actual)
    }
}
