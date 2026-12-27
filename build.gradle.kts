plugins {
    // The root's own check, which ktlintCheck is part of.
    base
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.roborazzi) apply false
}

// ktlint over every Kotlin file and build script, by the rules .editorconfig sets (#256). Run as its own command line,
// so the build needs no plugin for it: ktlintCheck tells what is out of format, ktlintFormat fixes what it can.
// ktlint-baseline.xml holds what was already there when a rule was turned on, so only new code must keep to it.
val ktlint: Configuration = configurations.create("ktlint")
dependencies {
    ktlint(libs.ktlint.cli) {
        attributes { attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL)) }
    }
}
// books/ is the private books repository and .claude/ holds other worktrees, neither part of this build.
val ktlintPatterns = listOf("**/*.kt", "**/*.kts", "!**/build/**", "!**/.gradle/**", "!**/.kotlin/**", "!books/**", "!.claude/**")
val ktlintBaseline = layout.projectDirectory.file("ktlint-baseline.xml")
val ktlintSources = fileTree(layout.projectDirectory) {
    include("**/*.kt", "**/*.kts")
    exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**", "books/**", ".claude/**")
}

val ktlintCheck = tasks.register<JavaExec>("ktlintCheck") {
    group = "verification"
    description = "Fails when a Kotlin file or build script is out of the format .editorconfig sets (#256)."
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    workingDir = layout.projectDirectory.asFile
    args(ktlintPatterns + listOf("--relative", "--baseline=ktlint-baseline.xml"))
    inputs.files(ktlintSources).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(layout.projectDirectory.file(".editorconfig")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(ktlintBaseline).withPathSensitivity(PathSensitivity.RELATIVE)
    val done = layout.buildDirectory.file("ktlint/checked")
    outputs.file(done)
    outputs.cacheIf { true }
    doLast { done.get().asFile.writeText("ok\n") }
}

tasks.register<JavaExec>("ktlintFormat") {
    group = "formatting"
    description = "Rewrites the Kotlin files and build scripts into the format .editorconfig sets (#256)."
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    workingDir = layout.projectDirectory.asFile
    args(ktlintPatterns + listOf("--relative", "--format", "--baseline=ktlint-baseline.xml"))
}

tasks.named("check") { dependsOn(ktlintCheck) }

class CountRow(val path: String, val ran: Int?, val floor: Int?, val status: String, val message: String?)

// Fails when a module ran fewer tests than its floor, so a run cut short can't pass as green (#274).
// Reads only results that already exist; run it after `check`.
tasks.register("verifyTestCounts") {
    group = "verification"
    description = "Fails when a module ran fewer tests than its floor in test-floors.properties (#274)."

    val floorsOverride: String? = providers.gradleProperty("testCountFloors").orNull
    val floorsFile: File = if (floorsOverride != null) file(floorsOverride)
    else layout.projectDirectory.file("test-floors.properties").asFile
    val label: String = providers.gradleProperty("testCountLabel")
        .orElse(System.getProperty("os.name")).get()
    val summaryPath: String? = providers.environmentVariable("GITHUB_STEP_SUMMARY").orNull
    val resultDirs: Map<String, File> = allprojects.associate {
        it.path to it.layout.buildDirectory.dir("test-results").get().asFile
    }

    mustRunAfter(allprojects.map { p -> p.tasks.withType<Test>() })

    doLast {
        // 1. Floors: one `:path=count` per line.
        val floors = sortedMapOf<String, Int>()
        val floorLines = floorsFile.readLines()
        for (index in floorLines.indices) {
            val line = floorLines[index].trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val where = "${floorsFile.path}:${index + 1}"
            val eq = line.indexOf('=')
            if (eq < 0) throw GradleException("$where: expected `:module=floor`")
            val path = line.substring(0, eq).trim()
            val floor = line.substring(eq + 1).trim().toIntOrNull()
            if (floor == null) throw GradleException("$where: floor is not an integer")
            if (floor < 1) throw GradleException("$where: floor must be at least 1")
            if (floors.containsKey(path)) throw GradleException("$where: module $path listed twice")
            floors[path] = floor
        }

        // 2. Counts: executed tests (tests minus skipped) in every XML under test-results.
        val counts = sortedMapOf<String, Int>()
        resultDirs.forEach { (path, dir) ->
            val xmls = if (dir.isDirectory) dir.walkTopDown().filter { it.isFile && it.extension == "xml" }.toList()
            else emptyList()
            if (xmls.isEmpty()) return@forEach
            var ran = 0
            for (xml in xmls) {
                var parsed: org.w3c.dom.Document? = null
                try {
                    parsed = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml)
                } catch (e: Exception) {
                    parsed = null
                }
                val doc = parsed ?: throw GradleException("unreadable test result: ${xml.path}")
                val suites = doc.getElementsByTagName("testsuite")
                for (i in 0 until suites.length) {
                    val suite = suites.item(i) as org.w3c.dom.Element
                    val tests = suite.getAttribute("tests").toIntOrNull() ?: 0
                    val skipped = suite.getAttribute("skipped").toIntOrNull() ?: 0
                    ran += tests - skipped
                }
            }
            counts[path] = ran
        }

        // 3. Evaluate.
        val rows = (floors.keys + counts.keys).toSortedSet().map { path ->
            val ran = counts[path]
            val floor = floors[path]
            when {
                ran == null -> CountRow(path, null, floor, "no results", "no results found, floor $floor")
                floor == null -> CountRow(
                    path, ran, null, "no floor",
                    "ran $ran tests but has no floor; add `$path=$ran` to test-floors.properties",
                )
                ran < floor -> CountRow(path, ran, floor, "below floor", "ran $ran tests, floor $floor")
                ran * 10L > floor * 11L -> CountRow(
                    path, ran, floor, "raise floor",
                    "ran $ran tests, more than 10% above floor $floor; raise the floor",
                )
                else -> CountRow(path, ran, floor, "ok", null)
            }
        }
        val failing = setOf("no results", "no floor", "below floor")

        // 4. Annotations.
        rows.forEach { row ->
            when (row.status) {
                in failing -> logger.lifecycle("::error title=Test count::${row.path} ${row.message}")
                "raise floor" -> logger.lifecycle("::notice title=Test count::${row.path} ${row.message}")
            }
        }

        // 5. Summary, before any failure is thrown.
        val summary = buildString {
            appendLine("### Kotlin test counts ($label)")
            appendLine()
            appendLine("| Module | Ran | Floor | Status |")
            appendLine("|---|---|---|---|")
            rows.forEach { r -> appendLine("| ${r.path} | ${r.ran ?: "—"} | ${r.floor ?: "—"} | ${r.status} |") }
        }
        if (summaryPath != null) File(summaryPath).appendText(summary + "\n") else logger.lifecycle(summary)

        // 6. Fail.
        val failed = rows.count { it.status in failing }
        if (failed > 0) throw GradleException("Kotlin test counts: $failed module(s) failed; see above")
    }
}
