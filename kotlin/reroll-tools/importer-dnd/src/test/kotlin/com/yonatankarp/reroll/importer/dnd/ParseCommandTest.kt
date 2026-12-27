package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The parse command: a book's page read whole by code into drafts, beside the ids of the rules the book requires.
class ParseCommandTest {
    private val pages = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages")

    // A folder holding the plugins and the books beside them, the rules plugin `fixture` among the plugins holding the
    // invented classes, spells and feats the pages' recorded reads name, with [extra] files of its own, and the shelf
    // holding the [others] files too, each by its path under the shelf.
    private fun aShelf(extra: Map<String, String> = emptyMap(), others: Map<String, String> = emptyMap()): File {
        val root = createTempDirectory("parse").toFile()
        val files = mapOf(
            "plugin.yaml" to "id: fixture\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
            "classes/core.yaml" to listOf("paladin", "druid").joinToString("") { slug ->
                "- { id: fixture:class/$slug, name: N, hitDie: d10, primaryAbilities: [str], savingThrows: [wis], " +
                    "weapons: [simple], armor: [], levels: [{ level: 1 }] }\n"
            },
            "spells/core.yaml" to listOf("fire-bolt", "hex-mark", "ember-hex").joinToString("") { slug ->
                "- { id: fixture:spell/$slug, name: N, level: 0, school: evocation, classes: [], castingTime: Action, " +
                    "range: Touch, components: V, duration: instantaneous, text: T, automation: text }\n"
            },
            "feats/core.yaml" to listOf("tough", "magic-initiate", "ember-adept").joinToString("") { slug ->
                "- { id: fixture:feat/$slug, name: N, category: general, text: T }\n"
            },
        ) + extra
        files.forEach { (path, text) -> root.resolve("plugins/rules/fixture/$path").apply { parentFile.mkdirs() }.writeText(text) }
        others.forEach { (path, text) -> root.resolve(path).apply { parentFile.mkdirs() }.writeText(text) }
        root.resolve("books").mkdirs()
        return root
    }

    @Test
    fun `a book's classes are drafted beside the classes and spells its rules hold`() {
        // Given
        val expected = drafted("classes", ClassesPage.expectedSlugs("ember-classes", "classes"), ClassesPage.expectedYaml("ember-classes", "classes"), ClassesPage.expectedNotes("ember-classes", "classes"))

        // When
        val actual = parsePage("ember-classes", "classes").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's subclasses are drafted naming the classes its rules hold`() {
        // Given
        val expected = drafted("subclasses", ClassesPage.expectedSlugs("ember-options", "subclasses"), ClassesPage.expectedYaml("ember-options", "subclasses"), ClassesPage.expectedNotes("ember-options", "subclasses"))

        // When
        val actual = parsePage("ember-options", "subclasses").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's features are drafted as their printed text`() {
        // Given
        val expected = drafted("features", ClassesPage.expectedSlugs("ember-handbook", "features"), ClassesPage.expectedYaml("ember-handbook", "features"), ClassesPage.expectedNotes("ember-handbook", "features"))

        // When
        val actual = parsePage("ember-handbook", "features").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's species are drafted`() {
        // Given
        val expected = drafted("species", OriginsPage.expectedSlugs("species"), OriginsPage.expectedYaml("species"), OriginsPage.expectedNotes("species"))

        // When
        val actual = parsePage("ember-origins", "species").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's backgrounds are drafted naming the feats its rules hold`() {
        // Given
        val expected = drafted("backgrounds", OriginsPage.expectedSlugs("backgrounds"), OriginsPage.expectedYaml("backgrounds"), OriginsPage.expectedNotes("backgrounds"))

        // When
        val actual = parsePage("ember-origins", "backgrounds").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's feats are drafted`() {
        // Given
        val expected = drafted("feats", OriginsPage.expectedSlugs("feats"), OriginsPage.expectedYaml("feats"), OriginsPage.expectedNotes("feats"))

        // When
        val actual = parsePage("ember-origins", "feats").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's equipment is drafted`() {
        // Given
        val expected = drafted("equipment", EquipmentPage.expectedSlugs("ember-armoury", "equipment"), EquipmentPage.expectedYaml("ember-armoury", "equipment"), EquipmentPage.expectedNotes("ember-armoury", "equipment"))

        // When
        val actual = parsePage("ember-armoury", "equipment").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's magic items are drafted with its equipment`() {
        // Given
        val expected = drafted("equipment", EquipmentPage.expectedSlugs("ember-hoard", "magic-items"), EquipmentPage.expectedYaml("ember-hoard", "magic-items"), EquipmentPage.expectedNotes("ember-hoard", "magic-items"))

        // When
        val actual = parsePage("ember-hoard", "equipment").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's companions are drafted`() {
        // Given
        val expected = drafted("companions", CompanionsPage.expectedSlugs("ember-kennel", "companions"), CompanionsPage.expectedYaml("ember-kennel", "companions"), CompanionsPage.expectedNotes("ember-kennel", "companions"))

        // When
        val actual = parsePage("ember-kennel", "companions").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's tables rolled on are drafted`() {
        // Given
        val expected = drafted("tables", TablesPage.expectedSlugs("ember-tables", "tables"), TablesPage.expectedYaml("ember-tables", "tables"), TablesPage.expectedNotes("ember-tables", "tables"))

        // When
        val actual = parsePage("ember-tables", "tables").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's tables looked up by a key are drafted`() {
        // Given
        val expected = drafted("lookups", TablesPage.expectedSlugs("ember-tables", "lookups"), TablesPage.expectedYaml("ember-tables", "lookups"), TablesPage.expectedNotes("ember-tables", "lookups"))

        // When
        val actual = parsePage("ember-tables", "lookups").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's encounter budgets are drafted`() {
        // Given
        val expected = drafted("budgets", TablesPage.expectedSlugs("ember-tables", "budgets"), TablesPage.expectedYaml("ember-tables", "budgets"), TablesPage.expectedNotes("ember-tables", "budgets"))

        // When
        val actual = parsePage("ember-tables", "budgets").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's Bastion facilities and events are drafted`() {
        // Given
        val expected = drafted("bastions", TablesPage.expectedSlugs("ember-dangers", "bastions"), TablesPage.expectedYaml("ember-dangers", "bastions"), TablesPage.expectedNotes("ember-dangers", "bastions"))

        // When
        val actual = parsePage("ember-dangers", "bastions").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's traps are drafted`() {
        // Given
        val expected = drafted("traps", TablesPage.expectedSlugs("ember-dangers", "traps"), TablesPage.expectedYaml("ember-dangers", "traps"), TablesPage.expectedNotes("ember-dangers", "traps"))

        // When
        val actual = parsePage("ember-dangers", "traps").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's hazards are drafted`() {
        // Given
        val expected = drafted("hazards", TablesPage.expectedSlugs("ember-dangers", "hazards"), TablesPage.expectedYaml("ember-dangers", "hazards"), TablesPage.expectedNotes("ember-dangers", "hazards"))

        // When
        val actual = parsePage("ember-dangers", "hazards").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's poisons are drafted`() {
        // Given
        val expected = drafted("poisons", TablesPage.expectedSlugs("ember-dangers", "poisons"), TablesPage.expectedYaml("ember-dangers", "poisons"), TablesPage.expectedNotes("ember-dangers", "poisons"))

        // When
        val actual = parsePage("ember-dangers", "poisons").let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's monsters are drafted casting the spells its rules hold`() {
        // Given
        val shelf = aShelf(extra = mapOf("spells/core.yaml" to Bestiary.spellsFile))
        val expected = drafted("monsters", Bestiary.expectedSlugs, Bestiary.expectedYaml, Bestiary.expectedNotes)

        // When
        val actual = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--input", pages.resolve("ember-bestiary.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's monsters cast the spells of rules that require a world`() {
        // Given
        val shelf = aShelf(
            extra = mapOf(
                "spells/core.yaml" to Bestiary.spellsFile,
                "plugin.yaml" to "id: fixture\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: realm, version: ^1 }\ndistribution: shipped\n",
            ),
            others = mapOf("plugins/worlds/realm/plugin.yaml" to "id: realm\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: shipped\n"),
        )
        val expected = drafted("monsters", Bestiary.expectedSlugs, Bestiary.expectedYaml, Bestiary.expectedNotes)

        // When
        val actual = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--input", pages.resolve("ember-bestiary.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    // The SRD ranks below every other book, so a spell both print is cast as the book's rules print it.
    @Test
    fun `a book's monsters cast a spell the rules and the srd they require both print as the rules print it`() {
        // Given
        val shelf = aShelf(
            extra = mapOf(
                "spells/core.yaml" to Bestiary.spellsFile,
                "plugin.yaml" to "id: fixture\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: shipped\n",
            ),
            others = mapOf(
                "plugins/rules/srd52/plugin.yaml" to "id: srd52\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/srd52/spells/core.yaml" to "- { id: srd52:spell/fire-bolt, name: Fire Bolt, level: 0, school: evocation, classes: [], " +
                    "castingTime: Action, range: 60 feet, components: V, duration: instantaneous, text: T, automation: full, " +
                    "activation: { cost: [action], targeting: { creatures: 1, range: 30, side: enemy }, " +
                    "resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d4 }, type: cold }] } } }\n",
            ),
        )
        val expected = drafted("monsters", Bestiary.expectedSlugs, Bestiary.expectedYaml, Bestiary.expectedNotes)

        // When
        val actual = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--input", pages.resolve("ember-bestiary.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    // A spell only a book's handbook prints, the second of the rules it requires, is cast from that handbook.
    @Test
    fun `a book's monsters cast the spells only the second of the rules plugins it requires holds`() {
        // Given
        val shelf = aShelf(
            extra = mapOf("spells/core.yaml" to Bestiary.spellsFile),
            others = mapOf(
                "plugins/rules/srd52/plugin.yaml" to "id: srd52\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/srd52/feats/core.yaml" to "- { id: srd52:feat/tough, name: N, category: general, text: T }\n",
            ),
        )
        val expected = drafted("monsters", Bestiary.expectedSlugs, Bestiary.expectedYaml, Bestiary.expectedNotes)

        // When
        val actual = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--requires", "srd52,fixture", "--input", pages.resolve("ember-bestiary.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    // Named before the book, the SRD still ranks below it, so a spell both print is cast as the book prints it. Of a
    // spell's printings the best-ranked with an activation is cast, the book's fire bolt here.
    @Test
    fun `a book's monsters cast a spell the srd named first and the rules named after both print as the rules print it`() {
        // Given
        val shelf = aShelf(
            extra = mapOf("spells/core.yaml" to Bestiary.spellsFile),
            others = mapOf(
                "plugins/rules/srd52/plugin.yaml" to "id: srd52\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/srd52/spells/core.yaml" to "- { id: srd52:spell/fire-bolt, name: Fire Bolt, level: 0, school: evocation, classes: [], " +
                    "castingTime: Action, range: 60 feet, components: V, duration: instantaneous, text: T, automation: full, " +
                    "activation: { cost: [action], targeting: { creatures: 1, range: 30, side: enemy }, " +
                    "resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d4 }, type: cold }] } } }\n",
            ),
        )
        val expected = drafted("monsters", Bestiary.expectedSlugs, Bestiary.expectedYaml, Bestiary.expectedNotes)

        // When
        val actual = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--requires", "srd52,fixture", "--input", pages.resolve("ember-bestiary.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat the srd named first and the rules named after both hold is named as the rules hold it`() {
        // Given
        val shelf = aShelf(
            others = mapOf(
                "plugins/rules/srd52/plugin.yaml" to "id: srd52\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/srd52/feats/core.yaml" to "- { id: srd52:feat/tough, name: N, category: general, text: T }\n",
            ),
        )
        val expected = drafted("backgrounds", OriginsPage.expectedSlugs("backgrounds"), OriginsPage.expectedYaml("backgrounds"), OriginsPage.expectedNotes("backgrounds"))

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "backgrounds", "--requires", "srd52,fixture", "--input", pages.resolve("ember-origins.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    // Two books D&D ranks alike: the one named first wins.
    @Test
    fun `a feat two rules plugins ranked alike both hold is named as the first named holds it`() {
        // Given
        val shelf = aShelf(
            others = mapOf(
                "plugins/rules/tome/plugin.yaml" to "id: tome\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/tome/feats/core.yaml" to "- { id: tome:feat/tough, name: N, category: general, text: T }\n",
            ),
        )
        val expected = drafted("backgrounds", OriginsPage.expectedSlugs("backgrounds"), OriginsPage.expectedYaml("backgrounds"), OriginsPage.expectedNotes("backgrounds"))

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "backgrounds", "--requires", "fixture,tome", "--input", pages.resolve("ember-origins.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    // The SRD ranks below every other book, so a feat both hold is named as the book's rules hold it.
    @Test
    fun `a feat the rules and the srd they require both hold is named as the rules hold it`() {
        // Given
        val shelf = aShelf(
            extra = mapOf(
                "plugin.yaml" to "id: fixture\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: shipped\n",
            ),
            others = mapOf(
                "plugins/rules/srd52/plugin.yaml" to "id: srd52\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/srd52/feats/core.yaml" to "- { id: srd52:feat/tough, name: N, category: general, text: T }\n",
            ),
        )
        val expected = drafted("backgrounds", OriginsPage.expectedSlugs("backgrounds"), OriginsPage.expectedYaml("backgrounds"), OriginsPage.expectedNotes("backgrounds"))

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "backgrounds", "--input", pages.resolve("ember-origins.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    // The book's own rules, read first whether or not `--requires` names them: a creature a cast spell raises is the
    // book's own monster of that name, not the required rules' one.
    @Test
    fun `an srd creature a monster's spell raises is the book's own monster of that name and cr`() {
        // Given
        val shelf = raisingShelf()
        val expected = listOf(true, false)

        // When
        val drafts = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--input", pages.resolve("ember-bestiary.html").path).drafts.values
        val actual = listOf(drafts.any { "monster: ember-bestiary:monster/thrall" in it }, drafts.any { "srd52:monster/thrall" in it })

        // Then
        assertEquals(expected, actual)
    }

    // A plugin the book does not require is not read, so its monster of the same name is never named.
    @Test
    fun `an srd creature a monster's spell raises is kept beside a plugin the book does not require`() {
        // Given
        val shelf = raisingShelf(
            own = false,
            others = mapOf(
                "plugins/rules/stranger/plugin.yaml" to "id: stranger\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/stranger/monsters/core.yaml" to thrall("stranger"),
            ),
        )
        val expected = listOf(true, false, "")

        // When
        val run = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--requires", "fixture,srd52", "--input", pages.resolve("ember-bestiary.html").path)
        val actual = listOf(run.drafts.values.any { "monster: srd52:monster/thrall" in it }, run.drafts.values.any { "stranger:" in it }, run.err)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's own rules named in requires too are read once to the same drafts`() {
        // Given
        val input = pages.resolve("ember-bestiary.html").path
        val unnamed = parse(raisingShelf(), "--plugin", "ember-bestiary", "--kind", "monsters", "--input", input)
        val expected = listOf(0, unnamed.out, unnamed.err, unnamed.drafts)

        // When
        val named = parse(raisingShelf(), "--plugin", "ember-bestiary", "--kind", "monsters", "--requires", "ember-bestiary,fixture", "--input", input)
        val actual = listOf(named.code, named.out, named.err, named.drafts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a broken requirement of a book's own rules named in requires too is told once`() {
        // Given
        val shelf = aShelf(
            others = mapOf(
                "books/rules/ember-origins/plugin.yaml" to "id: ember-origins\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: absent, version: ^1 }\ndistribution: private\n",
            ),
        )
        val expected = listOf(1 to "[ember-origins] missing plugin \"absent\"\n", 1 to "[ember-origins] missing plugin \"absent\"\n")

        // When
        val actual = listOf("fixture", "fixture,ember-origins").map { requires ->
            parse(shelf, "--plugin", "ember-origins", "--kind", "feats", "--requires", requires, "--input", pages.resolve("ember-origins.html").path)
                .let { it.code to it.err }
        }

        // Then
        assertEquals(expected, actual)
    }

    // Before its first import a book has no rules of its own: it is read beside the rules it requires alone.
    @Test
    fun `a book with no rules of its own yet is drafted beside the rules it requires telling nothing`() {
        // Given
        val shelf = aShelf(extra = mapOf("spells/core.yaml" to Bestiary.spellsFile))
        val expected = drafted("monsters", Bestiary.expectedSlugs, Bestiary.expectedYaml, Bestiary.expectedNotes) to (0 to "")

        // When
        val actual = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--input", pages.resolve("ember-bestiary.html").path)
            .let { (it.drafts to it.out.lines().take(4)) to (it.code to it.err) }

        // Then
        assertEquals(expected, actual)
    }

    // The rules `fixture` with the bestiary's spells, its fire bolt raising the SRD's thrall, the SRD beside them, and,
    // where [own], the book's own rules requiring the SRD and holding a thrall of their own, with [others] files too.
    private fun raisingShelf(own: Boolean = true, others: Map<String, String> = emptyMap()): File {
        val raise = """"onHit": [{"kind": "raiseCorpse", "monster": "srd52:monster/thrall", "range": 60, "creatureTypes": ["humanoid"], "all": false, "slain": true}], """
        val manifest = { plugin: String, requires: String ->
            "id: $plugin\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n$requires" + "distribution: shipped\n"
        }
        val ownRules = mapOf(
            "books/rules/ember-bestiary/plugin.yaml" to manifest("ember-bestiary", "requires:\n  - { plugin: srd52, version: ^1 }\n"),
            "books/rules/ember-bestiary/monsters/core.yaml" to thrall("ember-bestiary"),
        )
        return aShelf(
            extra = mapOf("spells/core.yaml" to Bestiary.spellsFile.replaceFirst("\"resolution\": {", "\"resolution\": {\n  $raise")),
            others = mapOf(
                "plugins/rules/srd52/plugin.yaml" to manifest("srd52", ""),
                "plugins/rules/srd52/monsters/core.yaml" to thrall("srd52"),
            ) + (if (own) ownRules else emptyMap()) + others,
        )
    }

    // The book's own rules rank first, read though `--requires` names only the SRD, so their printing of a spell is cast.
    @Test
    fun `a book's monsters cast a spell its own rules print as they print it, not as the srd does`() {
        // Given
        val shelf = castingShelf(own = fireBolt("ember-bestiary", OWN_DICE))
        val expected = listOf(true, false)

        // When
        val drafts = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--requires", "srd52", "--input", pages.resolve("ember-bestiary.html").path).drafts.values
        val actual = listOf(drafts.any { "dice: $OWN_DICE" in it }, drafts.any { "dice: $SRD_DICE" in it })

        // Then
        assertEquals(expected, actual)
    }

    // The Player's Handbook ranks above the SRD, whichever `--requires` names first.
    @Test
    fun `a book's monsters cast a spell the player's handbook and the srd both print as the handbook prints it`() {
        // Given
        val shelf = castingShelf(handbook = fireBolt("phb", HANDBOOK_DICE))
        val expected = listOf(true, false)

        // When
        val drafts = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--requires", "srd52,phb", "--input", pages.resolve("ember-bestiary.html").path).drafts.values
        val actual = listOf(drafts.any { "dice: $HANDBOOK_DICE" in it }, drafts.any { "dice: $SRD_DICE" in it })

        // Then
        assertEquals(expected, actual)
    }

    // Where neither the book's own rules nor the handbook print the spell, the SRD's printing is cast.
    @Test
    fun `a book's monsters cast a spell only the srd prints as the srd prints it`() {
        // Given
        val shelf = castingShelf(own = "", handbook = "")
        val expected = true

        // When
        val drafts = parse(shelf, "--plugin", "ember-bestiary", "--kind", "monsters", "--requires", "srd52,phb", "--input", pages.resolve("ember-bestiary.html").path).drafts.values
        val actual = drafts.any { "dice: $SRD_DICE" in it }

        // Then
        assertEquals(expected, actual)
    }

    // A shelf where the SRD prints an invented Fire Bolt of [SRD_DICE], beside the book's own rules and a handbook
    // printing the spells [own] and [handbook] write, each left out where null.
    private fun castingShelf(own: String? = null, handbook: String? = null): File {
        val manifest = { plugin: String, requires: String ->
            "id: $plugin\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n$requires" + "distribution: shipped\n"
        }
        val needsSrd = "requires:\n  - { plugin: srd52, version: ^1 }\n"
        val files = mapOf(
            "plugins/rules/srd52/plugin.yaml" to manifest("srd52", ""),
            "plugins/rules/srd52/spells/core.yaml" to fireBolt("srd52", SRD_DICE),
        ) + own?.let { mapOf("books/rules/ember-bestiary/plugin.yaml" to manifest("ember-bestiary", needsSrd), "books/rules/ember-bestiary/spells/core.yaml" to it.ifEmpty { "[]\n" }) }.orEmpty() +
            handbook?.let { mapOf("plugins/rules/phb/plugin.yaml" to manifest("phb", needsSrd), "plugins/rules/phb/spells/core.yaml" to it.ifEmpty { "[]\n" }) }.orEmpty()
        return aShelf(others = files)
    }

    // An invented Fire Bolt of [plugin]'s, a spell attack of [dice] Fire damage.
    private fun fireBolt(plugin: String, dice: String) =
        "- { id: $plugin:spell/fire-bolt, name: Fire Bolt, level: 0, school: evocation, classes: [], castingTime: Action, range: 60 feet, " +
            "components: V, duration: instantaneous, text: T, automation: full, activation: { cost: [action], " +
            "targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: $dice }, type: fire }] } } }\n"

    // An invented thrall of [plugin]'s, CR 1/4.
    private fun thrall(plugin: String) =
        "- { id: $plugin:monster/thrall, name: Thrall, size: medium, creatureType: undead, ac: 8, hp: 15, speed: 20, initiative: -2, " +
            "abilities: { str: 13, dex: 6, con: 16, int: 3, wis: 6, cha: 5 }, proficiency: 2, text: An invented thrall. CR 1/4 (XP 50) }\n"

    @Test
    fun `rules a book requires that are not installed are told and exit 1`() {
        // Given
        val expected = 1 to "[absent] missing plugin \"absent\"\n"

        // When
        val actual = parse(aShelf(), "--plugin", "ember-origins", "--kind", "feats", "--requires", "absent", "--input", pages.resolve("ember-origins.html").path)
            .let { it.code to it.err }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every rules plugin a book requires that is not installed is told in the order named`() {
        // Given
        val expected = 1 to "[absent] missing plugin \"absent\"\n[gone] missing plugin \"gone\"\n"

        // When
        val actual = parse(aShelf(), "--plugin", "ember-origins", "--kind", "feats", "--requires", "absent,fixture,gone", "--input", pages.resolve("ember-origins.html").path)
            .let { it.code to it.err }

        // Then
        assertEquals(expected, actual)
    }

    // The handbook requires the rules, so reading both meets the rules' missing requirement twice.
    @Test
    fun `a broken requirement two rules plugins a book requires share is told once`() {
        // Given
        val shelf = aShelf(
            extra = mapOf(
                "plugin.yaml" to "id: fixture\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: absent, version: ^1 }\ndistribution: shipped\n",
            ),
            others = mapOf(
                "plugins/rules/tome/plugin.yaml" to "id: tome\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: fixture, version: ^1 }\ndistribution: shipped\n",
            ),
        )
        val expected = 1 to "[fixture] missing plugin \"absent\"\n"

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "feats", "--requires", "fixture,tome", "--input", pages.resolve("ember-origins.html").path)
            .let { it.code to it.err }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a requires listing something that is no plugin id or a plugin twice is told how it is used and exits 2`() {
        // Given
        val expected = listOf(2 to true, 2 to true)

        // When
        val actual = listOf("fixture,", "fixture,fixture").map { requires ->
            parse(aShelf(), "--plugin", "ember-origins", "--kind", "feats", "--requires", requires, "--input", pages.resolve("ember-origins.html").path)
                .let { it.code to it.err.startsWith("Usage: import") }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every plugin missing among the rules a book requires is told, each on a line of its own`() {
        // Given
        val shelf = aShelf(
            extra = mapOf(
                "plugin.yaml" to "id: fixture\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: absent, version: ^1 }\n  - { plugin: gone, version: ^1 }\ndistribution: shipped\n",
            ),
        )
        val expected = 1 to "[fixture] missing plugin \"absent\"\n[fixture] missing plugin \"gone\"\n"

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "feats", "--input", pages.resolve("ember-origins.html").path)
            .let { it.code to it.err }

        // Then
        assertEquals(expected, actual)
    }

    // The game tells it so too: a plugin whose manifest cannot be read is not missing.
    @Test
    fun `a required plugin whose manifest cannot be read is told by its manifest's issues`() {
        // Given
        val shelf = aShelf(
            extra = mapOf(
                "plugin.yaml" to "id: fixture\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: broken, version: ^1 }\ndistribution: shipped\n",
            ),
            others = mapOf("plugins/rules/broken/plugin.yaml" to "id: broken\nkind: rules\nversion: nope\n"),
        )
        val expected = 1 to true

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "feats", "--input", pages.resolve("ember-origins.html").path)
            .let { told -> told.code to told.err.lines().any { it.startsWith("[broken] plugins/rules/broken/plugin.yaml: ") } }

        // Then
        assertEquals(expected, actual)
    }

    // Only the plugin installed twice is told, not every plugin the scan found wrong.
    @Test
    fun `a required plugin installed twice is told where its copies are`() {
        // Given
        val shelf = aShelf(
            others = mapOf(
                "books/rules/fixture/plugin.yaml" to "id: fixture\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/unrelated/plugin.yaml" to "id: unrelated\nkind: rules\nversion: nope\n",
            ),
        )
        val expected = 1 to true

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "feats", "--input", pages.resolve("ember-origins.html").path)
            .let { told -> told.code to (told.err.isNotEmpty() && told.err.lines().filter { it.isNotEmpty() }.all { it.startsWith("[fixture] ") }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a requires that names no plugin id is told how it is used and exits 2`() {
        // Given
        val expected = 2 to true

        // When
        val actual = parse(aShelf(), "--plugin", "ember-origins", "--kind", "feats", "--requires", "Not An Id", "--input", pages.resolve("ember-origins.html").path)
            .let { it.code to it.err.startsWith("Usage: import") }

        // Then
        assertEquals(expected, actual)
    }

    // The rules a book requires are most often another book's, imported into the books folder, not a shipped plugin.
    @Test
    fun `rules installed in the books folder are read`() {
        // Given
        val shelf = aShelf()
        shelf.resolve("plugins/rules/fixture").renameTo(shelf.resolve("books/rules/fixture").apply { parentFile.mkdirs() })
        val expected = drafted("backgrounds", OriginsPage.expectedSlugs("backgrounds"), OriginsPage.expectedYaml("backgrounds"), OriginsPage.expectedNotes("backgrounds"))

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "backgrounds", "--input", pages.resolve("ember-origins.html").path)
            .let { it.drafts to it.out.lines().take(4) }

        // Then
        assertEquals(expected, actual)
    }

    // A book whose id sorts after the SRD's still ranks above it, so the order is the rules' rank, not the ids'.
    @Test
    fun `a feat a book and the srd it requires both hold is named as the book holds it whatever their ids`() {
        // Given
        val shelf = aShelf(
            others = mapOf(
                "plugins/rules/tome/plugin.yaml" to "id: tome\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                    "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: shipped\n",
                "plugins/rules/tome/feats/core.yaml" to "- { id: tome:feat/tough, name: N, category: general, text: T }\n",
                "plugins/rules/srd52/plugin.yaml" to "id: srd52\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
                "plugins/rules/srd52/feats/core.yaml" to "- { id: srd52:feat/tough, name: N, category: general, text: T }\n",
            ),
        )
        val expected = true to false

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "backgrounds", "--requires", "tome", "--input", pages.resolve("ember-origins.html").path)
            .let { told -> told.drafts.values.any { "tome:feat/tough" in it } to told.drafts.values.any { "srd52:feat/tough" in it } }

        // Then
        assertEquals(expected, actual)
    }

    // The invented light gear page parsed beside the invented rules its gear is named after, with the book's [own] rules
    // files, and which of its drafts are written shedding or kindling light.
    private fun lightsParsed(own: Map<String, String> = emptyMap()): List<String> {
        val equipment = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/equipment")
        val manifest = { plugin: String, requires: String -> "id: $plugin\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n${requires}distribution: shipped\n" }
        val shelf = aShelf(
            others = mapOf(
                "plugins/rules/ember-rules/plugin.yaml" to manifest("ember-rules", ""),
                "plugins/rules/ember-rules/equipment/core.yaml" to equipment.resolve("ember-lights.rules.yaml").readText(),
            ) + own.mapKeys { "books/rules/ember-lights/${it.key}" } +
                (if (own.isEmpty()) emptyMap() else mapOf("books/rules/ember-lights/plugin.yaml" to manifest("ember-lights", "requires:\n  - { plugin: ember-rules, version: ^1 }\n"))),
        )
        val run = parse(shelf, "--plugin", "ember-lights", "--kind", "equipment", "--requires", "ember-rules", "--input", equipment.resolve("ember-lights.html").path)
        return run.drafts.filterValues { "sheds:" in it || "kindles: true" in it }.keys.sorted()
    }

    @Test
    fun `a book's light gear is drafted with the light the rules it requires shed or kindle where its text bears it out`() {
        // Given
        val expected = listOf("beam-lantern", "ember-lamp", "glow-stick", "strike-box").map { "equipment/$it" }

        // When
        val actual = lightsParsed()

        // Then
        assertEquals(expected, actual)
    }

    // The book's own rules rank first, but an item of theirs that sheds nothing lends nothing, so the next one lends.
    @Test
    fun `a book's own item that sheds no light leaves its light to the rules it requires`() {
        // Given
        val expected = listOf("beam-lantern", "ember-lamp", "glow-stick", "strike-box").map { "equipment/$it" }

        // When
        val actual = lightsParsed(own = mapOf("equipment/core.yaml" to "- { id: ember-lights:item/glow-stick, name: Glow Stick, type: gear, category: adventuring }\n"))

        // Then
        assertEquals(expected, actual)
    }

    // The book's own item that sheds light lends it before the rules it requires, whose item of that name the page does not bear out.
    @Test
    fun `a book's own item that sheds light lends it ahead of the rules it requires`() {
        // Given
        val expected = listOf("beam-lantern", "ember-lamp", "glow-stick", "short-taper", "strike-box").map { "equipment/$it" }

        // When
        val actual = lightsParsed(own = mapOf("equipment/core.yaml" to "- { id: ember-lights:item/short-taper, name: Short Taper, type: gear, category: adventuring, sheds: { bright: 5, dim: 5, hours: 1 } }\n"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown weapon is drafted with the range its row prints`() {
        // Given
        val expected = true

        // When
        val actual = parsePage("ember-armoury", "equipment").drafts["equipment/coal-knife"].orEmpty().contains("range:\n  normal: 20\n  long: 60\n")

        // Then
        assertEquals(expected, actual)
    }

    // A library keeps the page's sections, not all of it, so it drafts some of the page's entries, each as the page does.
    @Test
    fun `a book's library is parsed as its page is`() {
        // Given
        val shelf = aShelf()
        val books = shelf.resolve("books").path
        ImportCommandLine(StringBuilder(), StringBuilder()).run(listOf("library", "--books", books, "--plugin", "ember-origins", "--input", pages.resolve("ember-origins.html").path))
        val page = parsePage("ember-origins", "feats").drafts
        val expected = 0 to true

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "feats", "--library", "ember-origins")
            .let { told -> told.code to (told.drafts.isNotEmpty() && told.drafts.all { (slug, text) -> page[slug] == text }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a library that cannot be read is told and exits 1`() {
        // Given
        val shelf = aShelf()
        val expected = 1 to "Can't read the library ${shelf.resolve("books/library/absent").path}\n"

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "feats", "--library", "absent").let { it.code to it.err }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rules a book requires that cannot be read are told and exit 1 writing nothing`() {
        // Given
        val shelf = aShelf(mapOf("feats/core.yaml" to "- { id: fixture:feat/tough, name: Tough }\n"))
        val expected = Triple(
            1,
            "[fixture] plugins/rules/fixture/feats/core.yaml: 0.category: must be one of \"origin\", \"general\", \"fightingStyle\", " +
                "\"epicBoon\", \"darkGift\", \"dragonmark\", \"racial\"\n" +
                "[fixture] plugins/rules/fixture/feats/core.yaml: 0.text: missing, expected text\n",
            emptyMap<String, String>(),
        )

        // When
        val actual = parse(shelf, "--plugin", "ember-origins", "--kind", "feats", "--input", pages.resolve("ember-origins.html").path)
            .let { Triple(it.code, it.err, it.drafts) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no plugin no folder kind a plugin id that names no file another system or no page are told how it is used and exit 2`() {
        // Given
        val input = pages.resolve("ember-origins.html").path
        val expected = listOf(2, 2, 2, 2, 2)

        // When
        val actual = listOf(
            listOf("--kind", "feats", "--input", input),
            listOf("--plugin", "ember-origins", "--input", input),
            listOf("--plugin", "../ember", "--kind", "feats", "--input", input),
            listOf("--plugin", "ember-origins", "--kind", "feats", "--system", "d6", "--input", input),
            listOf("--plugin", "ember-origins", "--kind", "feats"),
        ).map { parse(aShelf(), *it.toTypedArray()).code }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page that cannot be read is told and exits 1`() {
        // Given
        val missing = pages.resolve("absent.html").path
        val expected = 1 to "Can't read $missing\n"

        // When
        val actual = parse(aShelf(), "--plugin", "ember-origins", "--kind", "feats", "--input", missing).let { it.code to it.err }

        // Then
        assertEquals(expected, actual)
    }

    // What a run of the command told, and the drafts it wrote, each draft's entry as its file prints it, by slug.
    private class Parsed(val code: Int, val out: String, val err: String, val drafts: Map<String, String>)

    private fun parse(root: File, vararg args: String): Parsed {
        val out = StringBuilder()
        val err = StringBuilder()
        val books = root.resolve("books")
        val code = ImportCommandLine(out, err).run(listOf("parse", "--books", books.path, "--requires", "fixture") + args)
        val drafts = books.resolve("import").walkTopDown().filter { it.isFile }.associate { file ->
            "${file.parentFile.name}/${file.name.removeSuffix(".yaml")}" to
                yamlText(checkNotNull((readYamlValue(file.readText()) as? Value.Mapping)?.get("entry")))
        }
        return Parsed(code, out.toString(), err.toString(), drafts)
    }

    // [page] parsed into the content folder [kind], as the plugin named after the page.
    private fun parsePage(page: String, kind: String): Parsed =
        parse(aShelf(), "--plugin", page, "--kind", kind, "--input", pages.resolve("$page.html").path)

    // What parsing a page into [kind] is to write, from what is recorded as read from it: each entry the rules read as
    // one of [kind] and whose slug names a file, as its draft prints it, by its folder and slug, the first of a slug read
    // twice; and the summary: the drafts written, the slugs left out as invalid, the count read twice and the notes
    // of those written on what they do not play.
    private fun drafted(kind: String, slugs: List<String>, yaml: List<String>, notes: List<Int>): Pair<Map<String, String>, List<String>> {
        val entries = slugs.indices.map { Triple(slugs[it], yaml[it], notes[it]) }.distinctBy { it.first }
        val (written, invalid) = entries.partition { (slug, text) ->
            FILE_NAME.matches(slug) && rules.refusals(kind, checkNotNull(readYamlValue(text))).isEmpty()
        }
        val summary = listOf(
            "Written: ${written.size}",
            "Invalid: ${invalid.joinToString(", ") { it.first }.ifEmpty { "none" }}",
            "Duplicates: ${slugs.size - entries.size}",
            "Abilities not automated: ${written.sumOf { it.third }}",
        )
        return written.associate { (slug, text) -> "$kind/$slug" to text } to summary
    }

    private companion object {
        // What D&D reads as an entry of each folder.
        val rules = DndImportSystem(emptyList(), null)

        // A slug a draft's file may be named by.
        val FILE_NAME = Regex("[a-z0-9][a-z0-9.-]*")

        // The dice each invented printing of Fire Bolt rolls, none a die the bestiary prints.
        const val OWN_DICE = "7d6"
        const val HANDBOOK_DICE = "15d6"
        const val SRD_DICE = "11d12"
    }
}
