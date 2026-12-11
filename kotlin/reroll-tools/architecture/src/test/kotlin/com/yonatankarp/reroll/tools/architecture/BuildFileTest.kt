package com.yonatankarp.reroll.tools.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

// What a build file hands its main code, in the one form read, and every other naming of a project told, never skipped.
class BuildFileTest {
    /** A multiplatform build file whose shared main code's dependencies block holds [line]. */
    private fun aBuildFileWhoseMainCodeHas(line: String) = """
        |kotlin {
        |    sourceSets {
        |        commonMain.dependencies {
        |            $line
        |        }
        |    }
        |}
        |""".trimMargin()

    @Test
    fun `a project handed to a configuration by its path is read and leaves nothing unread`() {
        // Given
        val build = BuildFile(aBuildFileWhoseMainCodeHas("api(project(\":reroll-domain:kernel\"))"))
        val expected = setOf("reroll-domain/kernel") to emptyList<String>()

        // When
        val actual = build.mainDependencies to build.unread

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a project named by a path argument is unread`() {
        // Given
        val line = "implementation(project(path = \":reroll-application:usecase\"))"
        val build = BuildFile(aBuildFileWhoseMainCodeHas(line))
        val expected = listOf(line)

        // When
        val actual = build.unread

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a project added to a configuration named in a text is unread`() {
        // Given
        val line = "add(\"implementation\", project(\":reroll-application:usecase\"))"
        val build = BuildFile(aBuildFileWhoseMainCodeHas(line))
        val expected = listOf(line)

        // When
        val actual = build.unread

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a project named with one of its configurations is unread`() {
        // Given
        val line = "implementation(project(\":reroll-application:usecase\", \"default\"))"
        val build = BuildFile(aBuildFileWhoseMainCodeHas(line))
        val expected = listOf(line)

        // When
        val actual = build.unread

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a typesafe project accessor is unread`() {
        // Given
        val line = "implementation(projects.rerollApplication.usecase)"
        val build = BuildFile(aBuildFileWhoseMainCodeHas(line))
        val expected = listOf(line)

        // When
        val actual = build.unread

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a project named only in a comment or a text is neither read nor unread`() {
        // Given
        val build = BuildFile(
            aBuildFileWhoseMainCodeHas(
                "// implementation(projects.rerollApplication.usecase)\n" +
                    "val note = \"implementation(project(path = \\\":reroll-app:headless\\\"))\"",
            ),
        )
        val expected = emptySet<String>() to emptyList<String>()

        // When
        val actual = build.mainDependencies to build.unread

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dependency in a block whose opener has test inside a longer word is main codes`() {
        // Given
        val build = BuildFile(
            """
            |if (latest && contest) {
            |    dependencies { implementation(project(":reroll-application:usecase")) }
            |}
            |""".trimMargin(),
        )
        val expected = setOf("reroll-application/usecase")

        // When
        val actual = build.mainDependencies

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a brace in a text opens no block`() {
        // Given
        val build = BuildFile(
            """
            |val note = "jvmTest {"
            |dependencies { implementation(project(":reroll-application:usecase")) }
            |""".trimMargin(),
        )
        val expected = setOf("reroll-application/usecase")

        // When
        val actual = build.mainDependencies

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a camel case test source set and test configuration hold no main dependency`() {
        // Given
        val build = BuildFile(
            """
            |kotlin {
            |    sourceSets {
            |        androidUnitTest.dependencies { implementation(project(":reroll-fixtures:system-d6")) }
            |    }
            |}
            |dependencies {
            |    androidTestImplementation(project(":reroll-app:headless"))
            |    testFixturesApi(project(":reroll-fixtures:system-d6-files"))
            |}
            |""".trimMargin(),
        )
        val expected = emptySet<String>()

        // When
        val actual = build.mainDependencies

        // Then
        assertEquals(expected, actual)
    }
}
