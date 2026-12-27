package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's rules manifest coming to require its new world plugin, every line it does not add kept where it can be.
class WorldManifestTest {
    private val head = "id: fen\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n"

    private fun requiringFenWorld(manifest: String) = requiringWorld(manifest, "fen-world")

    // Comments, a blank line between items and quoting kept, as the old step kept them.
    @Test
    fun `a block list gains the world after its last item`() {
        // Given
        val manifest = "# top\n${head}requires:\n  # first\n  - plugin: cinder-sage # inline\n    version: \"^1\"\n\n  - plugin: 'ashen'\n    version: ^1\ndistribution: private\n"
        val expected = "# top\n${head}requires:\n  # first\n  - plugin: cinder-sage # inline\n    version: \"^1\"\n\n  - plugin: 'ashen'\n    version: ^1\n  - plugin: fen-world\n    version: ^1\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a comment after the list stays after the world`() {
        // Given
        val manifest = "${head}requires:\n  - plugin: ashen\n    version: ^1\n# trailing comment\n\ndistribution: private\n"
        val expected = "${head}requires:\n  - plugin: ashen\n    version: ^1\n  - plugin: fen-world\n    version: ^1\n# trailing comment\n\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    // A deliberate difference: the old step laid the list out again at two spaces; the port keeps its indent.
    @Test
    fun `a list at no indent gains the world at no indent past a blank line`() {
        // Given
        val manifest = "${head}requires:\n- plugin: ashen\n  version: ^1\n\n- plugin: cinder-sage\n  version: ^1\ndistribution: private\n"
        val expected = "${head}requires:\n- plugin: ashen\n  version: ^1\n\n- plugin: cinder-sage\n  version: ^1\n- plugin: fen-world\n  version: ^1\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a list at four spaces gains the world at four spaces`() {
        // Given
        val manifest = "${head}requires:\n    - plugin: ashen\n      version: ^1\ndistribution: private\n"
        val expected = "${head}requires:\n    - plugin: ashen\n      version: ^1\n    - plugin: fen-world\n      version: ^1\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    // A deliberate difference: the old step indented the comment as the list's; the port keeps it as written.
    @Test
    fun `a comment at the margin between items keeps the list going`() {
        // Given
        val manifest = "${head}requires:\n  - plugin: ashen\n    version: ^1\n# between\n  - plugin: cinder-sage\n    version: ^1\ndistribution: private\n"
        val expected = "${head}requires:\n  - plugin: ashen\n    version: ^1\n# between\n  - plugin: cinder-sage\n    version: ^1\n  - plugin: fen-world\n    version: ^1\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flow list gains the world on its line`() {
        // Given
        val manifest = "${head}requires: [ { plugin: ashen, version: ^1 } ]\ndistribution: private\n"
        val expected = "${head}requires: [ { plugin: ashen, version: ^1 }, { plugin: fen-world, version: ^1 } ]\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty flow list holds only the world`() {
        // Given
        val manifest = "${head}requires: []\ndistribution: private\n"
        val expected = "${head}requires: [ { plugin: fen-world, version: ^1 } ]\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a comment after a flow list is kept after it`() {
        // Given
        val manifest = "${head}requires: [] # none yet\ndistribution: private\n"
        val expected = "${head}requires: [ { plugin: fen-world, version: ^1 } ] # none yet\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    // A deliberate difference: the old step wrote the list on one line; a flow list over several lines is not edited
    // by line, so the manifest is written again from its values.
    @Test
    fun `a flow list over several lines is written again from the manifest's values`() {
        // Given
        val manifest = "${head}requires: [\n  { plugin: ashen, version: ^1 }\n]\ndistribution: private\n"
        val expected = "${head}requires:\n  - plugin: ashen\n    version: ^1\n  - plugin: fen-world\n    version: ^1\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    // A deliberate difference: the old step failed here. Blank lines at the end are dropped and the list ends the file.
    @Test
    fun `a manifest that requires nothing gains the list at its end`() {
        // Given
        val manifest = "${head}distribution: private\n\n\n"
        val expected = "${head}distribution: private\nrequires:\n  - plugin: fen-world\n    version: ^1\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a manifest with no final newline that requires nothing gains the list on a line of its own`() {
        // Given
        val manifest = "${head}distribution: private"
        val expected = "${head}distribution: private\nrequires:\n  - plugin: fen-world\n    version: ^1\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a comment holding a bracket after a flow list is kept after it`() {
        // Given
        val manifest = "${head}requires: [] # see [notes]\ndistribution: private\n"
        val expected = "${head}requires: [ { plugin: fen-world, version: ^1 } ] # see [notes]\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }

    // An edit by line would give the manifest its list twice, which does not read back, so it is written again from
    // its values.
    @Test
    fun `a list under a quoted name is written again from the manifest's values`() {
        // Given
        val manifest = "${head}\"requires\": []\ndistribution: private\n"
        val expected = "${head}requires:\n  - plugin: fen-world\n    version: ^1\ndistribution: private\n"

        // When
        val actual = requiringFenWorld(manifest)

        // Then
        assertEquals(expected, actual)
    }
}
