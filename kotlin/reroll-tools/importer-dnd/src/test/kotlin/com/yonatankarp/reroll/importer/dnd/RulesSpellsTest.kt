package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.kernel.content.ContentId
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The spells of a book's rules found by name among invented printings (`monsters/printings.content.json`, the ids in
// the order written), beside what the lookup gave (`monsters/printings.json`), and the rules' answers recorded for the
// invented bestiary and casts.
class RulesSpellsTest {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/monsters")
    private val content = (readYamlValue(File(folder, "printings.content.json").readText()) as Value.Sequence).items.map { it as Value.Mapping }
    private val looked = readYamlValue(File(folder, "printings.json").readText()) as Value.Mapping
    private val ids = content.map { checkNotNull(ContentId.parse((it["id"] as Value.Text).text)) }
    private val printings = RulesSpells(ids) { id -> content.firstOrNull { it["id"] == Value.Text("$id") }?.let(::yamlOf) }

    private fun written(id: String): String = jsonText(content.first { it["id"] == Value.Text(id) })

    private fun recorded(seam: String): List<Value.Mapping> = listOf("ember-bestiary.rules.json", "casts.rules.json").flatMap { file ->
        (readYamlValue(File(folder, file).readText()) as Value.Sequence).items.map { it as Value.Mapping }.filter { it["seam"] == Value.Text(seam) }
    }

    @Test
    fun `a spell is its printing with an activation, read with the defaults its file leaves out in the schema's order`() {
        // Given
        val expected = jsonText(looked["Ash Lance"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Ash Lance") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name finds the spell whose slug it makes`() {
        // Given
        val expected = jsonText(looked["ASH  lance!"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("ASH  lance!") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two printings with an activation the first is the spell`() {
        // Given
        val expected = jsonText(looked["Cinder Veil"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Cinder Veil") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of printings with no activation the first is the spell`() {
        // Given
        val expected = jsonText(looked["Quiet Hum"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Quiet Hum") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name no spell has finds none`() {
        // Given
        val expected = jsonText(looked["Nothing Here"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Nothing Here") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of another kind by the name is no spell`() {
        // Given
        val expected = jsonText(looked["Lone Feat"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Lone Feat") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printing the schema refuses is the spell as its file writes it`() {
        // Given
        val expected = written("a-book:spell/ember-squall")

        // When
        val actual = jsonText(printings.spell("Ember Squall") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    // Stray Key writes a targeting key at its top, a key another map of the schema names: refused, not kept as newer.
    @Test
    fun `a printing the schema refuses keeps its place before a later one`() {
        // Given
        val expected = written("a-book:spell/stray-key")

        // When
        val actual = jsonText(printings.spell("Stray Key") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printing at the edge of what the schema takes is read through it`() {
        // Given
        val names = listOf(
            "Even Cost", // a cost the list of costs takes
            "Ninth Bell", // the highest level there is
        )
        val expected = names.map { jsonText(looked[it] ?: Value.Null) }

        // When
        val actual = names.map { jsonText(printings.spell(it) ?: Value.Null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printing the schema refuses for any one flaw is the spell as its file writes it`() {
        // Given
        val refused = listOf(
            "Odd Cost" to "a-book:spell/odd-cost", // one item of a list no option takes
            "Endless Hum" to "a-book:spell/endless-hum", // a word no literal is
            "Long Wait" to "a-book:spell/long-wait", // a number past any count
            "Half Step" to "a-book:spell/half-step", // a level between two
            "Bad Class" to "a-book:spell/bad-class", // a class named by no id
            "Numbered Name" to "a-book:spell/numbered-name", // a name that is a number
            "Shy Rite" to "a-book:spell/shy-rite", // a flag written as a word
        )
        val expected = refused.map { (_, id) -> written(id) }

        // When
        val actual = refused.map { (name) -> jsonText(printings.spell(name) ?: Value.Null) }

        // Then
        assertEquals(expected, actual)
    }

    // The schema's patterns end at the end of the text, as the schema library reads them: an id with a line break after
    // it is no id, so the printing is refused and kept as its file writes it.
    @Test
    fun `a class id with a line break after it is refused as the schema's pattern refuses it`() {
        // Given
        val printing = content.first { it["id"] == Value.Text("b-book:spell/ash-lance") }
        val broken = Value.Mapping(printing.entries.map { (key, value) -> key to if (key == "classes") Value.Sequence(listOf(Value.Text("a-book:class/ember-adept\n"))) else value })
        val lookup = RulesSpells(listOf(checkNotNull(ContentId.parse("b-book:spell/ash-lance")))) { yamlOf(broken) }
        val expected = jsonText(broken)

        // When
        val actual = jsonText(lookup.spell("Ash Lance") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    // The printing of [id] with each key of [changed] written in its place, or added after the others.
    private fun printingWith(id: String, vararg changed: Pair<String, Value>): Value.Mapping {
        val printing = content.first { it["id"] == Value.Text(id) }
        val kept = printing.entries.map { (key, value) -> key to (changed.firstOrNull { it.first == key }?.second ?: value) }
        return Value.Mapping(kept + changed.filter { (key) -> printing[key] == null })
    }

    // A lookup over the one [printing], as the rules list its id.
    private fun lookupOf(printing: Value.Mapping): RulesSpells =
        RulesSpells(listOf(checkNotNull(ContentId.parse((printing["id"] as Value.Text).text)))) { yamlOf(printing) }

    @Test
    fun `a printing that writes its activation as null has none, and a later printing with one is the spell`() {
        // Given
        val nulled = printingWith("a-book:spell/ash-lance", "activation" to Value.Null)
        val lookup = RulesSpells(ids) { id -> (if ("$id" == "a-book:spell/ash-lance") nulled else content.firstOrNull { it["id"] == Value.Text("$id") })?.let(::yamlOf) }
        val expected = jsonText(looked["Ash Lance"] ?: Value.Null)

        // When
        val actual = jsonText(lookup.spell("Ash Lance") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    // An optional key the schema reads is left out when missing, never when written as null, which it refuses.
    @Test
    fun `a printing that writes an optional key as null is refused and kept as its file writes it`() {
        // Given
        val printing = printingWith("b-book:spell/ash-lance", "reprint" to Value.Null)
        val expected = jsonText(printing)

        // When
        val actual = jsonText(lookupOf(printing).spell("Ash Lance") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printing that writes a list as one word is refused and kept as its file writes it`() {
        // Given
        val printing = printingWith("b-book:spell/ash-lance", "classes" to Value.Text("a-book:class/ember-adept"))
        val expected = jsonText(printing)

        // When
        val actual = jsonText(lookupOf(printing).spell("Ash Lance") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    // A key written since the schema was, one no map of it names, is kept as written after the keys the printing reads.
    @Test
    fun `a key no map of the schema names is kept after the keys a printing reads, its defaults filled`() {
        // Given
        val printing = printingWith("a-book:spell/ash-lance", "tone" to Value.Text("low"))
        val expected = jsonText(Value.Sequence(listOf(Value.Flag(false), Value.Text("tone"), Value.Text("low"))))

        // When
        val read = lookupOf(printing).spell("Ash Lance")
        val actual = jsonText(Value.Sequence(listOf(read?.get("ritual") ?: Value.Null, Value.Text(read?.entries?.last()?.first.orEmpty()), read?.get("tone") ?: Value.Null)))

        // Then
        assertEquals(expected, actual)
    }

    // Keys no map of the schema names keep the order the file writes them in, not an alphabetical one.
    @Test
    fun `keys no map of the schema names keep the file's order`() {
        // Given
        val printing = printingWith("a-book:spell/ash-lance", "zeta" to Value.Text("z"), "alpha" to Value.Text("a"))
        val expected = listOf("zeta", "alpha")

        // When
        val read = lookupOf(printing).spell("Ash Lance")
        val actual = read?.entries?.map { it.first }?.takeLast(2)

        // Then
        assertEquals(expected, actual)
    }

    // A shape-change's Temporary Hit Points are the schema's default where the printing leaves them out, though its
    // targeting writes a key the schema has no map for.
    @Test
    fun `an activation with a key no map of the schema names is still read with its defaults`() {
        // Given
        val activation = readYamlValue(
            """
            cost: [action, slot]
            targeting: { creatures: 1, range: 60, side: any, glimpsed: true }
            resolution:
              kind: save
              ability: wis
              dc: { add: [{ kind: spellSaveDc }] }
              onFail: [{ kind: polymorph, duration: { concentration: true, minutes: 60 } }]
            """.trimIndent(),
        )
        val printing = printingWith("b-book:spell/ash-lance", "activation" to activation)
        val expected = jsonText(Value.Sequence(listOf(Value.Flag(true), Value.Text("glimpsed"))))

        // When
        val read = lookupOf(printing).spell("Ash Lance")?.get("activation") as? Value.Mapping
        val targeting = read?.get("targeting") as? Value.Mapping
        val shape = ((read?.get("resolution") as? Value.Mapping)?.get("onFail") as? Value.Sequence)?.items?.firstOrNull() as? Value.Mapping
        val actual = jsonText(Value.Sequence(listOf(shape?.get("tempHp") ?: Value.Null, Value.Text(targeting?.entries?.last()?.first.orEmpty()))))

        // Then
        assertEquals(expected, actual)
    }

    // A value the schema takes as anything is kept as written, and the rest of the printing read with its defaults.
    @Test
    fun `a value the schema takes as anything is kept within a printing it reads`() {
        // Given
        val stress = readYamlValue("[{ strain: 1 }]")
        val effect = Value.Mapping(listOf("kind" to Value.Text("copySpell"), "maxLevel" to Value.Number(3.0), "stress" to stress))
        val activation = content.first { it["id"] == Value.Text("b-book:spell/ash-lance") }["activation"] as Value.Mapping
        val printing = printingWith("b-book:spell/ash-lance", "activation" to Value.Mapping(activation.entries + ("selfEffects" to Value.Sequence(listOf(effect)))))
        val expected = jsonText(Value.Sequence(listOf(Value.Flag(false), stress)))

        // When
        val read = lookupOf(printing).spell("Ash Lance")
        val selfEffect = ((read?.get("activation") as? Value.Mapping)?.get("selfEffects") as? Value.Sequence)?.items?.firstOrNull() as? Value.Mapping
        val actual = jsonText(Value.Sequence(listOf(read?.get("ritual") ?: Value.Null, selfEffect?.get("stress") ?: Value.Null)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whether a resolution does something is the rules' answer`() {
        // Given
        val calls = recorded("doesSomething")
        val expected = calls.map { it["out"] }

        // When
        val actual = calls.map { Value.Flag(printings.doesSomething(it["resolution"] as Value.Mapping)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an activation a higher slot makes is the rules' scaling`() {
        // Given
        val calls = recorded("scaleActivation")
        val expected = calls.map { jsonText(it["out"] ?: Value.Null) }

        // When
        val actual = calls.map {
            jsonText(printings.scaleActivation(it["activation"] as Value.Mapping, it["step"] as Value.Mapping, (it["times"] as Value.Number).number))
        }

        // Then
        assertEquals(expected, actual)
    }

    // An invented spell raising [raised], read beside the SRD's thrall (CR 1/4) and the [others] monsters, each as
    // its id, name and CR; what it names it raises, and what was told of it.
    private fun raising(vararg others: Triple<String, String, String>, raised: String = "srd52:monster/thrall"): Pair<String, List<String>> =
        raisingAmong(
            (listOf(Triple("srd52:monster/thrall", "Thrall", "1/4")) + others).map { (id, name, cr) ->
                """{"id": "$id", "name": "$name", "text": "An invented monster. CR $cr (XP 0)"}"""
            },
            raised,
        )

    // An invented thrall of [plugin]'s printing no CR, with AC 8, [hp] and its six abilities.
    private fun uncounted(plugin: String, hp: Int) =
        """{"id": "$plugin:monster/thrall", "name": "Thrall", "ac": 8, "hp": $hp, "abilities": {"str": 13, "dex": 6, "con": 16, "int": 3, "wis": 6, "cha": 5}}"""

    // An invented spell raising [raised], read beside the [monsters] written as JSON; what it names it raises, and what
    // was told of it.
    private fun raisingAmong(monsters: List<String>, raised: String = "srd52:monster/thrall"): Pair<String, List<String>> {
        val spell = readYamlValue(
            """{"id": "a-book:spell/raise-thrall", "name": "Raise Thrall", "level": 3, "activation": {"cost": ["action"], """ +
                """"targeting": {"self": true}, "resolution": {"kind": "automatic", "effects": [{"kind": "animate", "monster": "$raised"}]}}}""",
        ) as Value.Mapping
        val entries = listOf(spell) + monsters.map { readYamlValue(it) as Value.Mapping }
        val lookup = RulesSpells(entries.map { checkNotNull(ContentId.parse((it["id"] as Value.Text).text)) }) { id -> entries.firstOrNull { it["id"] == Value.Text("$id") }?.let(::yamlOf) }
        val named = Regex(""""monster": "([^"]+)"""").find(jsonText(lookup.spell("Raise Thrall") ?: Value.Null))?.groupValues?.get(1).orEmpty()
        return named to lookup.kept
    }

    @Test
    fun `an srd monster printing no cr is the other plugin's where their ac hp and abilities are the same`() {
        // Given
        val expected = "a-book:monster/thrall" to emptyList<String>()

        // When
        val actual = raisingAmong(listOf(uncounted("srd52", 15), uncounted("a-book", 15)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an srd monster printing no cr is kept and told where the other's hp differs`() {
        // Given
        val expected = "srd52:monster/thrall" to
            listOf("srd52:monster/thrall kept: a-book:monster/thrall or the SRD's prints no CR, and their AC, HP or abilities differ")

        // When
        val actual = raisingAmong(listOf(uncounted("srd52", 15), uncounted("a-book", 22)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an srd monster a spell names is the one of its name another plugin read holds at a lower or the same cr`() {
        // Given
        val expected = listOf("a-book:monster/thrall" to emptyList<String>(), "a-book:monster/thrall" to emptyList())

        // When
        val actual = listOf("1/8", "1/4").map { cr -> raising(Triple("a-book:monster/thrall", "THRALL", cr)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an srd monster a spell names is kept where two other plugins hold one of its name`() {
        // Given
        val expected = "srd52:monster/thrall" to listOf("srd52:monster/thrall kept: a-book:monster/thrall, b-book:monster/thrall share its name")

        // When
        val actual = raising(Triple("a-book:monster/thrall", "Thrall", "1/4"), Triple("b-book:monster/thrall", "Thrall", "1/4"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an srd monster a spell names is kept, the weaker, where the other is of a higher cr`() {
        // Given
        val expected = "srd52:monster/thrall" to listOf("srd52:monster/thrall kept: a-book:monster/thrall has a higher CR")

        // When
        val actual = raising(Triple("a-book:monster/thrall", "Thrall", "1"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an srd monster a spell names is kept where the other is named otherwise but for case and punctuation`() {
        // Given
        val expected = "srd52:monster/thrall" to listOf("srd52:monster/thrall kept: a-book:monster/thrall is not named as it is")

        // When
        val actual = raising(Triple("a-book:monster/thrall", "Thrall Lord", "1/8"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster a spell names that is not the srd's is left as written`() {
        // Given
        val expected = "c-book:monster/thrall" to emptyList<String>()

        // When
        val actual = raising(Triple("a-book:monster/thrall", "Thrall", "1/8"), Triple("c-book:monster/thrall", "Thrall", "1/8"), raised = "c-book:monster/thrall")

        // Then
        assertEquals(expected, actual)
    }
}
