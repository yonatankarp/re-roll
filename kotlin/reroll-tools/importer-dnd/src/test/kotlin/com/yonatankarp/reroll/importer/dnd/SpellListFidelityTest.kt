package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where the book and the oracle disagree the book wins: invented stat blocks whose spells the oracle lost or cast
// short, read over invented spells with the rules' own answers (deliberate differences, `importer-slices.md`).
class SpellListFidelityTest {
    private val spells = listOf(
        """{ id: "tome:spell/spark", name: Spark, level: 0, school: evocation, classes: [], castingTime: Action, range: 60 feet,
            components: V, duration: instantaneous, text: T, automation: full,
            activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy },
              resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d8 }, type: cold }] } },
            cantrip: { perTier: { addDice: 1d8 } } }""",
        """{ id: "tome:spell/flame-wave", name: Flame Wave, level: 3, school: evocation, classes: [], castingTime: Action,
            range: 60 feet, components: V, duration: instantaneous, text: T, automation: full,
            activation: { cost: [action, slot], targeting: { area: { shape: sphere, radius: 20 }, range: 60, side: enemy },
              resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] },
                damage: [{ amount: { dice: 6d6 }, type: fire }], onSuccessDamage: half, onFail: [], onSuccess: [] } } }""",
        """{ id: "tome:spell/far-step", name: Far Step, level: 7, school: conjuration, classes: [], castingTime: Action,
            range: 10 feet, components: V, duration: instantaneous, text: T, automation: text, outOfCombat: utility }""",
        """{ id: "tome:spell/dry-gust", name: Dry Gust, level: 1, school: evocation, classes: [], castingTime: Action,
            range: 60 feet, components: V, duration: instantaneous, text: T, automation: full,
            activation: { cost: [action, slot], targeting: { self: true }, resolution: { kind: automatic, effects: [] } } }""",
        """{ id: "tome:spell/far-glare", name: Far Glare, level: 2, school: divination, classes: [], castingTime: Action,
            range: 60 feet, components: V, duration: instantaneous, text: T, automation: full,
            activation: { cost: [action, slot], outOfCombat: true, targeting: { creatures: 1, range: 60, side: enemy },
              resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 2d6 }, type: radiant }] } } }""",
        """{ id: "tome:spell/slow-mend", name: Slow Mend, level: 3, school: necromancy, classes: [], castingTime: 1 hour,
            range: 60 feet, components: V, duration: instantaneous, text: T, automation: full, outOfCombat: castingTime,
            activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy },
              resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 3d6 }, type: necrotic }] } } }""",
        """{ id: "tome:spell/soft-drop", name: Soft Drop, level: 1, school: transmutation, classes: [], castingTime: Reaction,
            range: 60 feet, components: V, duration: instantaneous, text: T, automation: full, outOfCombat: utility,
            activation: { cost: [reaction, slot], trigger: { falls: true, within: 60 }, targeting: { self: true },
              resolution: { kind: automatic, effects: [{ kind: teleport, distance: 30 }] } } }""",
        """{ id: "tome:spell/quick-ward", name: Quick Ward, level: 1, school: abjuration, classes: [], castingTime: Reaction,
            range: self, components: V, duration: instantaneous, text: T, automation: full,
            activation: { cost: [reaction, slot], outOfCombat: scene, trigger: { hitByAttack: true }, targeting: { self: true },
              resolution: { kind: automatic, effects: [{ kind: teleport, distance: 30 }] } } }""",
    ).map { readYamlValue(it) as Value.Mapping }
    private val ids = spells.map { checkNotNull(ContentId.parse((it["id"] as Value.Text).text)) }
    private val book = SpellBook(RulesSpells(ids) { id -> spells.firstOrNull { it["id"] == Value.Text("$id") }?.let(::yamlOf) })

    private fun block(title: String, rest: String) =
        """<div class="stat-block"><h3>$title</h3><p>Medium Undead, Neutral</p><p><strong>AC</strong> 15</p><p><strong>HP</strong> 90 (12d8 + 36)</p>""" +
            """<p><strong>Speed</strong> 30 ft.</p><div class="stats"><table class="physical abilities-saves"><tbody><tr><th>Str</th><td>10</td><td>+0</td><td>+0</td></tr>""" +
            """<tr><th>Dex</th><td>14</td><td>+2</td><td>+2</td></tr><tr><th>Con</th><td>16</td><td>+3</td><td>+3</td></tr></tbody></table>""" +
            """<table class="mental abilities-saves"><tbody><tr><th>Int</th><td>18</td><td>+4</td><td>+4</td></tr><tr><th>Wis</th><td>12</td><td>+1</td><td>+1</td></tr>""" +
            """<tr><th>Cha</th><td>10</td><td>+0</td><td>+0</td></tr></tbody></table></div><p><strong>CR</strong> 9 (XP 5,000; PB +4)</p>$rest</div>"""

    private val warden = block(
        "Hollow Warden",
        """<p class="monster-header">Actions</p><p><strong><em>Spellcasting.</em></strong> The warden casts one of the following spells, """ +
            """using Intelligence as the spellcasting ability (spell save DC 16, +8 to hit with spell attacks):</p><p><strong>At Will:</strong> Spark</p>""" +
            "\n<strong>2/Day Each:</strong> Flame Wave<br><strong>1/Day Each:</strong> Far Step, Dry Gust\n\n" +
            """<p class="monster-header">Reactions</p><p><strong><em>Flinch.</em></strong> The warden flinches.</p>""",
    )

    private val sage = block(
        "Hollow Sage",
        """<p><strong><em>Spellcasting.</em></strong> The sage is an 11th-level spellcaster. Its spellcasting ability is Intelligence """ +
            """(spell save DC 15, +7 to hit with spell attacks). It has the following spells prepared:</p><p>Cantrips (at will): Spark</p>""" +
            """<p>3rd level (3 slots): Flame Wave</p>""",
    )

    private fun read(html: String): Value.Mapping = parseMonstersFromHtml(html, "hollow", book).single().let { parsed ->
        val actions = (parsed.entry as Value.Mapping).itemsAt("actions").map { it as Value.Mapping }
        Value.Mapping(
            listOf(
                "actions" to Value.Sequence(actions.map { Value.Text("${it.textAt("name")} ${it.numberAt("perDay")?.let(::numberText) ?: "at will"}") }),
                "spark" to (actions.firstOrNull { it.textAt("name") == "Spark" }?.let(::diceOf) ?: Value.Null),
                "notes" to Value.Sequence(parsed.notes.map(Value::Text)),
            ),
        )
    }

    private fun diceOf(action: Value.Mapping): Value =
        ((((action["activation"] as Value.Mapping)["resolution"] as Value.Mapping).itemsAt("damage").first() as Value.Mapping)["amount"] as Value.Mapping)["dice"]
            ?: Value.Null

    @Test
    fun `a spell list's tiers printed after the paragraph's closing tag are read, and its spells left out are told`() {
        // Given
        val expected = jsonText(
            readYamlValue(
                """{ actions: ["Spark at will", "Flame Wave 2"], spark: 1d8,
                     notes: ["no combat use: Far Step", "not automated: Dry Gust", "not automated: Flinch"] }""",
            ),
        )

        // When
        val actual = jsonText(read(warden))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip of a caster whose level the block prints grows to that level's tier`() {
        // Given
        val expected = jsonText(readYamlValue("""{ actions: ["Spark at will", "Flame Wave 3"], spark: 3d8, notes: [] }"""))

        // When
        val actual = jsonText(read(sage))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cast that makes no action leaves its spells to the entry's own note`() {
        // Given
        val html = block(
            "Hollow Clerk",
            """<p class="monster-header">Actions</p><p><strong><em>Bite.</em></strong> <em>Melee Attack Roll:</em> +5, reach 5 ft. """ +
                """<em>Hit:</em> 6 (1d8 + 2) Piercing damage.</p><p><strong><em>Errand.</em></strong> The clerk casts Far Step or Dry Gust, """ +
                """using Intelligence as the spellcasting ability.</p>""",
        )
        val expected = listOf("not automated: Errand")

        // When
        val actual = parseMonstersFromHtml(html, "hollow", book).single().notes

        // Then
        assertEquals(expected, actual)
    }

    // Each action's name, its activation's keys in order, and its mark for outside a fight.
    private fun marks(html: String): Value = Value.Mapping(
        ((parseMonstersFromHtml(html, "hollow", book).single().entry as Value.Mapping).itemsAt("actions")).map { action ->
            val activation = (action as Value.Mapping)["activation"] as Value.Mapping
            action.textAt("name").orEmpty() to Value.Mapping(
                listOf("keys" to Value.Sequence(activation.entries.map { Value.Text(it.first) }), "outOfCombat" to (activation["outOfCombat"] ?: Value.Null)),
            )
        },
    )

    @Test
    fun `a spell the rules mark for outside a fight is an action marked as its activation is, or for a scene, and is not told`() {
        // Given
        val html = block(
            "Hollow Seer",
            """<p class="monster-header">Actions</p><p><strong><em>Spellcasting.</em></strong> The seer casts one of the following spells, """ +
                """using Intelligence as the spellcasting ability (spell save DC 16, +8 to hit with spell attacks):</p><p><strong>At Will:</strong> Spark</p>""" +
                """<p><strong>1/Day Each:</strong> Far Glare, Slow Mend</p>""",
        )
        val expected = jsonText(
            readYamlValue(
                """{ actions: ["Spark at will", "Far Glare 1", "Slow Mend 1"], spark: 1d8, notes: [],
                     marks: { Spark: { keys: [cost, targeting, resolution], outOfCombat: null },
                       Far Glare: { keys: [cost, outOfCombat, targeting, resolution], outOfCombat: true },
                       Slow Mend: { keys: [cost, outOfCombat, targeting, resolution], outOfCombat: scene } } }""",
            ),
        )

        // When
        val actual = jsonText(read(html).with("marks" to marks(html)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cast of spells marked for outside a fight only is a marked action, with no note`() {
        // Given
        val html = block(
            "Hollow Scout",
            """<p class="monster-header">Actions</p><p><strong><em>Bite.</em></strong> <em>Melee Attack Roll:</em> +5, reach 5 ft. """ +
                """<em>Hit:</em> 6 (1d8 + 2) Piercing damage.</p><p><strong><em>Watch.</em></strong> The scout casts Far Glare, """ +
                """using Intelligence as the spellcasting ability.</p>""",
        )
        val expected = jsonText(readYamlValue("""{ actions: ["Bite at will", "Far Glare at will"], spark: null, notes: [] }"""))

        // When
        val actual = jsonText(read(html))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell marked for outside a fight, on the spell or on its activation, that a Reaction casts on its trigger is unmarked`() {
        // Given
        val html = block(
            "Hollow Glider",
            """<p class="monster-header">Reactions</p><p><strong><em>Soft Landing (1/Day).</em></strong> The glider casts Soft Drop """ +
                """or Quick Ward in response to the spell's trigger, using Intelligence as the spellcasting ability.</p>""",
        )
        val expected = jsonText(
            readYamlValue(
                """{ Soft Drop: { keys: [cost, trigger, targeting, resolution], outOfCombat: null },
                     Quick Ward: { keys: [cost, trigger, targeting, resolution], outOfCombat: null } }""",
            ),
        )

        // When
        val actual = jsonText(marks(html))

        // Then
        assertEquals(expected, actual)
    }
}
