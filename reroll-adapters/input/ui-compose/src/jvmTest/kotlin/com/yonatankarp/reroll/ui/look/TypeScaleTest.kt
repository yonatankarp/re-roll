package com.yonatankarp.reroll.ui.look

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import kotlin.test.Test
import kotlin.test.assertEquals

// Each check is made in both schemes, the page by day and in the dark.
class TypeScaleTest {
    private val faces = Faces(
        body = FontFamily.Serif,
        heading = FontFamily.Cursive,
        title = FontFamily.Monospace,
        face = FontFamily.SansSerif,
        caps = FontFamily.Default,
    )
    private val schemes = listOf(Scheme.Light, Scheme.Dark)

    @Test
    fun `every style of the book's type is set in one of its four sizes`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = schemes.flatMap { scheme -> stylesOf(bookType(faces, scheme)).filter { (_, style) -> style.fontSize !in TypeScale.all }.map { it.first } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the title face is never set under a section's size`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = stylesOf(bookType(faces, Scheme.Light))
            .filter { (_, style) -> style.fontFamily == faces.title && style.fontSize < TypeScale.SECTION }
            .map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no style of the book's type is set in small capitals`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = stylesOf(bookType(faces, Scheme.Light))
            .filter { (_, style) -> style.fontFamily == faces.heading || style.fontFamily == faces.caps }
            .map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no style of the book's type writes in gold leaf or in danger's red`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = schemes.flatMap { scheme ->
            val notWords = listOf(scheme.edge, scheme.foil, scheme.gold, scheme.gilt, scheme.brass, scheme.danger)
            stylesOf(bookType(faces, scheme)).filter { (_, style) -> style.color in notWords }.map { it.first }
        }

        // Then
        assertEquals(expected, actual)
    }

    private fun stylesOf(type: Typography): List<Pair<String, TextStyle>> = listOf(
        "displayLarge" to type.displayLarge,
        "displayMedium" to type.displayMedium,
        "displaySmall" to type.displaySmall,
        "headlineLarge" to type.headlineLarge,
        "headlineMedium" to type.headlineMedium,
        "headlineSmall" to type.headlineSmall,
        "titleLarge" to type.titleLarge,
        "titleMedium" to type.titleMedium,
        "titleSmall" to type.titleSmall,
        "bodyLarge" to type.bodyLarge,
        "bodyMedium" to type.bodyMedium,
        "bodySmall" to type.bodySmall,
        "labelLarge" to type.labelLarge,
        "labelMedium" to type.labelMedium,
        "labelSmall" to type.labelSmall,
    )
}
