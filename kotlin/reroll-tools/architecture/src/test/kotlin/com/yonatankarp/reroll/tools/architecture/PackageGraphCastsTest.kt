package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// Main code holds no hard cast and no non-null assertion: generics, sealed types and nullable checks stand in for them.
class PackageGraphCastsTest {
    private companion object {
        const val CASTS = "Main code may not cast or force a value non-null (as, !!): "
    }

    @Test
    fun `main code that casts is refused`() {
        // Given
        val tavern = mapOf("tavern" to listOf(aSourceFile("tavern", "val ale = drink as Ale")))
        val expected = listOf("$CASTS$ROOT.tavern -> as")

        // When
        val actual = PackageGraph(tavern).violations

        // Then
        assertEquals(expected, actual)
    }

    // Picking one variant of a sealed type with a safe cast is left to rule 3's wording, still being settled.
    @Test
    fun `main code that casts safely is not refused`() {
        // Given
        val tavern = mapOf("tavern" to listOf(aSourceFile("tavern", "val ale = drink as? Ale")))
        val expected = emptyList<String>()

        // When
        val actual = PackageGraph(tavern).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `main code that casts inside a texts template is refused`() {
        // Given
        val tavern = mapOf("tavern" to listOf(aSourceFile("tavern", "val sign = \"\${(drink as Ale).name} on tap\"")))
        val expected = listOf("$CASTS$ROOT.tavern -> as")

        // When
        val actual = PackageGraph(tavern).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `main code that forces a value non-null is refused`() {
        // Given
        val tavern = mapOf("tavern" to listOf(aSourceFile("tavern", "val ale = tap.pour()!!")))
        val expected = listOf("$CASTS$ROOT.tavern -> !!")

        // When
        val actual = PackageGraph(tavern).violations

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an import alias a typealias and text or comments that say as are no cast`() {
        // Given
        val tavern = mapOf(
            "tavern" to listOf(
                aSourceFile(
                    "tavern",
                    "import $ROOT.tavern.cellar.Barrel as Cask\n" +
                        "typealias Keg = Cask\n" +
                        "// served as it comes!!\n" +
                        "val sign = \"as fresh as it gets!!\"\n" +
                        "val empty = tap != null && !tap.full",
                ),
                aSourceFile("tavern.cellar", ""),
            ),
        )
        val expected = emptyList<String>()

        // When
        val actual = PackageGraph(tavern).violations

        // Then
        assertEquals(expected, actual)
    }
}
