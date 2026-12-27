package com.yonatankarp.reroll.tools.architecture

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// Only the use cases' build script opts their main code into playing a session's run on; any other script Gradle reads,
// the root's and the settings among them, that opts in or turns the compiler's opt-in errors off is refused.
class BuildScriptOptInsTest {
    private companion object {
        const val REFUSED = "Only reroll-application/usecase/build.gradle.kts may opt into PlaysTheRun, and no build script may turn off an opt-in error: "
        const val OPT_IN = "kotlin { compilerOptions { optIn.add(\"com.yonatankarp.reroll.application.port.input.play.PlaysTheRun\") } }\n"
    }

    private fun File.written(path: String, text: String) = resolve(path).apply { parentFile.mkdirs() }.writeText(text)

    @Test
    fun `the use cases' build script opting in is not refused`() {
        // Given
        val scripts = mapOf("reroll-application/usecase/build.gradle.kts" to OPT_IN)
        val expected = emptyList<String>()

        // When
        val actual = buildScriptOptIns(scripts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the root's script the settings and another application module's script opting in are refused`() {
        // Given
        val scripts = mapOf(
            "build.gradle.kts" to "subprojects { $OPT_IN}",
            "settings.gradle.kts" to "gradle.beforeProject { $OPT_IN}",
            "reroll-application/port/build.gradle.kts" to OPT_IN,
        )
        val expected = listOf(
            REFUSED + "build.gradle.kts -> PlaysTheRun; reroll-application/port/build.gradle.kts -> PlaysTheRun; " +
                "settings.gradle.kts -> PlaysTheRun",
        )

        // When
        val actual = buildScriptOptIns(scripts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a groovy script opting in in single quotes is refused`() {
        // Given
        val scripts = mapOf("buildSrc/conventions.gradle" to "kotlin { compilerOptions { optIn.add('com.yonatankarp.reroll.application.port.input.play.PlaysTheRun') } }\n")
        val expected = listOf(REFUSED + "buildSrc/conventions.gradle -> PlaysTheRun")

        // When
        val actual = buildScriptOptIns(scripts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a script that turns an opt-in error off is refused even the use cases'`() {
        // Given
        val scripts = mapOf("reroll-application/usecase/build.gradle.kts" to "kotlin { compilerOptions { freeCompilerArgs.add(\"-Xwarning-level=OPT_IN_USAGE_ERROR:disabled\") } }\n")
        val expected = listOf(REFUSED + "reroll-application/usecase/build.gradle.kts -> OPT_IN_USAGE_ERROR")

        // When
        val actual = buildScriptOptIns(scripts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a script that only names it in a comment is not refused`() {
        // Given
        val scripts = mapOf("build.gradle.kts" to "// No module but the use cases opts into PlaysTheRun.\n/* OPT_IN_USAGE_ERROR */\n")
        val expected = emptyList<String>()

        // When
        val actual = buildScriptOptIns(scripts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every script gradle reads is read and what a build writes is not`() {
        // Given
        val root = createTempDirectory("build").toFile()
        listOf(
            "settings.gradle.kts", "build.gradle.kts", "gradle.properties", "reroll-adapters/input/bot/build.gradle.kts",
            "buildSrc/build.gradle.kts", "build-logic/conventions/src/main/kotlin/reroll.gradle.kts", "reroll-plugins/old/build.gradle",
            "build/generated.gradle.kts", ".gradle/cached.gradle.kts", "reroll-adapters/input/bot/src/commonMain/kotlin/Bot.kt",
            "build-logic/src/main/kotlin/Conventions.kt", "build-logic/build/generated/Accessors.kt",
        ).forEach { root.written(it, it) }
        val expected = listOf(
            "build-logic/conventions/src/main/kotlin/reroll.gradle.kts", "build-logic/src/main/kotlin/Conventions.kt",
            "build.gradle.kts", "buildSrc/build.gradle.kts",
            "gradle.properties", "reroll-adapters/input/bot/build.gradle.kts", "reroll-plugins/old/build.gradle", "settings.gradle.kts",
        )

        // When
        val actual = buildScripts(root).keys.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the architecture check refuses java main code and build logic it cannot read`() {
        // Given
        val root = createTempDirectory("build").toFile()
        val bot = "reroll-adapters/input/bot"
        root.written("settings.gradle.kts", "includeBuild(\"conventions\")\n")
        root.written("$bot/build.gradle.kts", "kotlin { jvm() }\n")
        root.written("$bot/src/commonMain/kotlin/Bot.kt", aSourceFile("bot", "fun play() = Unit"))
        root.written("$bot/src/jvmMain/java/Undo.java", "class Undo {}\n")
        root.written("$bot/src/jvmTest/java/UndoTest.java", "class UndoTest {}\n")
        root.written("third-party/opus/src/main/java/Opus.java", "class Opus {}\n")
        root.written("buildSrc/src/main/groovy/Conventions.groovy", "class Conventions {}\n")
        root.written("build-logic/src/main/groovy/Conventions.groovy", "class Conventions {}\n")
        root.written("build-logic/settings.gradle.kts", "includeBuild(\"../conventions\")\n")
        // Only the root's settings may include build-logic: a nested one names its own folder's.
        root.written("reroll-plugins/old/settings.gradle.kts", "includeBuild(\"build-logic\")\n")
        val edges = root.resolve("edges.txt").apply { writeText("$bot=\n") }
        val sources = root.resolve("sources.txt").apply { writeText("$bot=$bot/src/commonMain/kotlin\n") }
        val expected = listOf(
            "Main code is Kotlin, whose compiler holds it to the opt-in; Java is held to none: $bot/src/jvmMain/java/Undo.java",
            "Build logic in code is build-logic's alone, its Kotlin and scripts, which the check reads for the opt-in: buildSrc; " +
                "build-logic/src/main/groovy/Conventions.groovy; build-logic/settings.gradle.kts -> includeBuild; " +
                "reroll-plugins/old/settings.gradle.kts -> includeBuild; settings.gradle.kts -> includeBuild",
        )

        // When
        val actual = violations(root, listOf(bot), edges, sources)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the architecture check reads build-logic, the one build included, and refuses an opt-in in its plugins`() {
        // Given
        val root = createTempDirectory("build").toFile()
        val bot = "reroll-adapters/input/bot"
        root.written("settings.gradle.kts", "pluginManagement { includeBuild(\"build-logic\") }\n")
        root.written("build-logic/build.gradle.kts", "plugins { `kotlin-dsl` }\n")
        root.written("build-logic/src/main/kotlin/reroll.kotlin-multiplatform.gradle.kts", OPT_IN)
        root.written("build-logic/src/main/kotlin/Conventions.kt", "fun optIn(kotlin: Kotlin) { $OPT_IN}")
        root.written("$bot/build.gradle.kts", "plugins { id(\"reroll.kotlin-multiplatform\") }\n")
        root.written("$bot/src/commonMain/kotlin/Bot.kt", aSourceFile("bot", "fun play() = Unit"))
        val edges = root.resolve("edges.txt").apply { writeText("$bot=\n") }
        val sources = root.resolve("sources.txt").apply { writeText("$bot=$bot/src/commonMain/kotlin\n") }
        val expected = listOf(
            REFUSED + "build-logic/src/main/kotlin/Conventions.kt -> PlaysTheRun; " +
                "build-logic/src/main/kotlin/reroll.kotlin-multiplatform.gradle.kts -> PlaysTheRun",
        )

        // When
        val actual = violations(root, listOf(bot), edges, sources)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the architecture check refuses java in a nested third-party folder and a script applied from outside the build`() {
        // Given
        val root = createTempDirectory("build").toFile()
        val bot = "reroll-adapters/input/bot"
        root.written("$bot/build.gradle.kts", "apply(from = \"../../../../zz-optin.gradle\")\napply(from = \"https://example.com/x.gradle\")\napply(from = \"inside.gradle\")\n")
        root.written("$bot/inside.gradle", "\n")
        root.written("$bot/src/commonMain/kotlin/Bot.kt", aSourceFile("bot", "fun play() = Unit"))
        root.written("$bot/src/jvmMain/java/third-party/ZzJ.java", "class ZzJ {}\n")
        root.written("buildSrc/build/leftover.txt", "\n")
        root.resolve("build-logic").mkdirs()
        val edges = root.resolve("edges.txt").apply { writeText("$bot=\n") }
        val sources = root.resolve("sources.txt").apply { writeText("$bot=$bot/src/commonMain/kotlin\n") }
        val expected = listOf(
            "Main code is Kotlin, whose compiler holds it to the opt-in; Java is held to none: $bot/src/jvmMain/java/third-party/ZzJ.java",
            "A script applies only scripts inside the build, by a plain path: " +
                "$bot/build.gradle.kts -> \"../../../../zz-optin.gradle\"); $bot/build.gradle.kts -> \"https://example.com/x.gradle\")",
        )

        // When
        val actual = violations(root, listOf(bot), edges, sources)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the architecture check refuses a root build script that opts every module in`() {
        // Given
        val root = createTempDirectory("build").toFile()
        val bot = "reroll-adapters/input/bot"
        root.written("build.gradle.kts", "subprojects { $OPT_IN}")
        root.written("$bot/build.gradle.kts", "kotlin { jvm() }\n")
        root.written("$bot/src/commonMain/kotlin/Bot.kt", aSourceFile("bot", "fun play() = Unit"))
        val edges = root.resolve("edges.txt").apply { writeText("$bot=\n") }
        val sources = root.resolve("sources.txt").apply { writeText("$bot=$bot/src/commonMain/kotlin\n") }
        val expected = listOf(REFUSED + "build.gradle.kts -> PlaysTheRun")

        // When
        val actual = violations(root, listOf(bot), edges, sources)

        // Then
        assertEquals(expected, actual)
    }
}
