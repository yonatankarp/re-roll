package com.yonatankarp.reroll.tools.architecture

import com.yonatankarp.reroll.tools.architecture.tavern.Bench
import com.yonatankarp.reroll.tools.architecture.tavern.aCask
import kotlin.io.path.createTempDirectory
import kotlin.reflect.KVisibility
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DocsTest {
    @Test
    fun `a marked region is replaced and the text around it kept`() {
        // Given
        val document = "# The inn\n\n<!-- generated: rooms -->\nold rooms\n<!-- end generated: rooms -->\n\nBy hand.\n"
        val rooms = mapOf("rooms" to "hall, kitchen")
        val expected =
            "# The inn\n\n<!-- generated: rooms -->\nhall, kitchen\n<!-- end generated: rooms -->\n\nBy hand.\n"

        // When
        val actual = withRegions(document, rooms)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a region the document does not mark is refused`() {
        // Given
        val document = "# The inn\n\n<!-- generated: rooms -->\n<!-- end generated: rooms -->\n"
        val regions = mapOf("rooms" to "hall", "stables" to "two stalls")
        val expected = "$ARCHITECTURE marks the regions [rooms], the generator writes [rooms, stables]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { withRegions(document, regions) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a modules main sources are read and its test sources are not`() {
        // Given
        val module = createTempDirectory("inn").toFile()
        val hall = aSourceFile("inn.hall", "class Bench")
        val kitchen = aSourceFile("inn.kitchen", "class Oven")
        module.resolve("src/commonMain/kotlin/inn/Hall.kt").apply { parentFile.mkdirs() }.writeText(hall)
        module.resolve("src/jvmMain/kotlin/inn/Kitchen.kt").apply { parentFile.mkdirs() }.writeText(kitchen)
        val hallTest = aSourceFile("inn.hall", "class BenchTest")
        module.resolve("src/commonTest/kotlin/inn/HallTest.kt").apply { parentFile.mkdirs() }.writeText(hallTest)
        val expected = listOf(hall, kitchen)

        // When
        val actual = mainSources(module)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package that shows no class says so in place of a diagram it cannot draw`() {
        // Given
        val hidden = listOf(aCask()::class)
        val privateHidden = Settings(hiddenVisibilities = setOf(KVisibility.PRIVATE))
        val expected = true

        // When
        val actual = packagePage("inn", "inn.cellar", hidden, privateHidden).let { "It shows no class" in it && "```mermaid" !in it }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package that shows a class draws its diagram`() {
        // Given
        val shown = listOf(Bench::class)
        val diagram = "```mermaid\n${classDiagram(shown, Settings())}\n```"
        val expected = true

        // When
        val actual = diagram in packagePage("inn", "inn.hall", shown, Settings())

        // Then
        assertEquals(expected, actual)
    }
}
