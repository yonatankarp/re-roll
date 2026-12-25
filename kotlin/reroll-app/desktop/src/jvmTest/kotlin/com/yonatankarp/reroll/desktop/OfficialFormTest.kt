package com.yonatankarp.reroll.desktop

import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.interactive.form.PDCheckBox
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The player keeps a copy of D&D's form in their content folder, or does not, and fills it from Ash's sheet.
class OfficialFormTest {
    private val folder: Path = createTempDirectory("content-")
    private val scratch: Path = createTempDirectory("printed-")
    private val form: Path = folder.resolve(DND_FORM)
    private val filling = FormFields(mapOf("CharacterName" to "Ash", "AC" to "16", "Wpn Name 9" to "Club"), setOf("Check Box 11"))

    private fun aKeptForm(): Path {
        Files.createDirectories(form.parent)
        return aFormAt(form, listOf("CharacterName", "AC", "HPMax"), listOf("Check Box 11", "Check Box 18"))
    }

    @Test
    fun `the form is found where the player keeps it`() {
        // Given
        aKeptForm()

        // When
        val actual = OfficialForm(form, Watched(), { filling }, scratch).found()

        // Then
        assertTrue(actual)
    }

    @Test
    fun `no form is found where the player keeps none`() {
        // When
        val actual = OfficialForm(form, Watched(), { filling }, scratch).found()

        // Then
        assertFalse(actual)
    }

    @Test
    fun `no form is found where the game has no content folder`() {
        // When
        val actual = OfficialForm(null, Watched(), { filling }, scratch).found()

        // Then
        assertFalse(actual)
    }

    @Test
    fun `the form is filled with the sheet's words, a field the form lacks passed over and one not named left blank`() {
        // Given
        aKeptForm()
        val viewer = Watched()
        val expected = mapOf("CharacterName" to "Ash", "AC" to "16", "HPMax" to "")

        // When
        OfficialForm(form, viewer, { filling }, scratch).fill(ashsSheet())
        val actual = Loader.loadPDF(viewer.shown.single().toFile()).use { pdf ->
            expected.keys.associateWith { pdf.documentCatalog.acroForm.getField(it).valueAsString }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the form's boxes are ticked as the sheet ticks them`() {
        // Given
        aKeptForm()
        val viewer = Watched()
        val expected = listOf(true, false)

        // When
        OfficialForm(form, viewer, { filling }, scratch).fill(ashsSheet())
        val actual = Loader.loadPDF(viewer.shown.single().toFile()).use { pdf ->
            listOf("Check Box 11", "Check Box 18").map { (pdf.documentCatalog.acroForm.getField(it) as PDCheckBox).isChecked }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's copy of the form is left as it was`() {
        // Given
        val expected = Files.readAllBytes(aKeptForm()).toList()

        // When
        OfficialForm(form, Watched(), { filling }, scratch).fill(ashsSheet())
        val actual = Files.readAllBytes(form).toList()

        // Then
        assertEquals(expected, actual)
    }
}
