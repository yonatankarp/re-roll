package com.yonatankarp.reroll.tools.architecture

import java.io.File
import kotlin.reflect.KClass

/** Where the generated pages go, under the root of the build. */
const val CLASSES = "docs/classes"

/** The architecture document, whose `generated:` regions this tool writes. */
const val ARCHITECTURE = "docs/architecture.md"

/** What regenerates every page; a page and the drift test's failure say it. */
const val REGENERATE = "./gradlew :tools:architecture:generate"

/**
 * Every generated file under [root], by its path from [root]: one page per main package of each of [modules], and the
 * architecture document with its regions rewritten.
 */
fun generate(root: File, modules: List<String>, settings: Settings): Map<String, String> {
    val graph = PackageGraph(modules.associateWith { mainSources(root.resolve(it)) })
    val pages = graph.packagesOf.flatMap { (module, packages) ->
        packages.map { name -> page(module, name) to packagePage(module, name, classesOf(name), settings) }
    }.toMap()
    val regions = mapOf(
        "components" to mermaid(components(graph, settings)),
        "baseline" to "```text\n${baseline(graph)}\n```",
        "index" to index(graph),
    ) + settings.views.associate { view ->
        view.name to mermaid(classDiagram(view.types.flatMap { it.withNested() }, settings))
    }
    return pages + (ARCHITECTURE to withRegions(root.resolve(ARCHITECTURE).readText(), regions))
}

/** The texts of a module's main source files: those under a `src/<target>Main` folder. */
fun mainSources(module: File): List<String> = module.resolve("src").listFiles().orEmpty()
    .filter { it.isDirectory && it.name.endsWith("Main") }
    .flatMap { set -> set.walk().filter { it.isFile && it.extension == "kt" } }
    .sortedBy { it.invariantSeparatorsPath }
    .map { it.readText() }

/**
 * [document] with the text between each `<!-- generated: name -->` line and its `<!-- end generated: name -->` line
 * replaced by the region of that name. A region with no markers, or markers with no region, is refused.
 */
fun withRegions(document: String, regions: Map<String, String>): String {
    val marked = Regex(
        """(<!-- generated: (.+?) -->\n)(.*?)(<!-- end generated: \2 -->)""",
        RegexOption.DOT_MATCHES_ALL,
    )
    val names = marked.findAll(document).map { it.groupValues[2] }.toList()
    require(names.sorted() == regions.keys.sorted()) {
        "$ARCHITECTURE marks the regions ${names.sorted()}, the generator writes ${regions.keys.sorted()}"
    }
    return marked.replace(document) { match ->
        match.groupValues[1] + regions.getValue(match.groupValues[2]) + "\n" + match.groupValues[4]
    }
}

private fun page(module: String, name: String): String = "$CLASSES/$module/${name.short()}.md"

/**
 * The page of package [name] of [module]: its class diagram, or, where it shows no class (a package of functions, or
 * of classes the diagrams hide), a line that says so, since an empty diagram cannot be drawn.
 */
internal fun packagePage(module: String, name: String, classes: List<KClass<*>>, settings: Settings): String {
    val up = "../".repeat(module.count { it == '/' } + 2)
    val diagram = classDiagram(classes, settings)
    val shown = if (diagram == classDiagram(emptyList(), settings)) NO_CLASS else mermaid(diagram)
    return """
        |# `${name.short()}`
        |
        |The classes of `$name`, in `$module`. Generated from the compiled classes by `$REGENERATE`, and checked by
        |`./gradlew check`; do not edit. How to read it:
        |[architecture.md, section 5](${up}architecture.md#5-level-4-classes).
        |
        |$shown
        |""".trimMargin()
}

/** What the page of a package that shows no class says in place of its diagram. */
private const val NO_CLASS = "It shows no class: what it declares are functions, and classes the diagrams hide."

private fun index(graph: PackageGraph): String =
    (listOf("| Module | Packages |", "|---|---|") + graph.packagesOf.map { (module, packages) ->
        val links = packages.joinToString { "[`${it.short()}`](${page(module, it).removePrefix("docs/")})" }
        "| `$module` | $links |"
    }).joinToString("\n")

private fun mermaid(diagram: String): String = "```mermaid\n$diagram\n```"

private fun KClass<*>.withNested(): List<KClass<*>> = listOf(this) + nestedClasses.flatMap { it.withNested() }
