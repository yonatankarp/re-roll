package com.yonatankarp.reroll.tools.architecture

import java.nio.file.Path

/**
 * The source directories each module's main code is compiled from, by module (`reroll-domain/kernel`), each as a path
 * from the root of the build, as Gradle's own model holds them: the architecture module's `moduleEdges` task writes
 * them, and [moduleLists] reads what it wrote.
 *
 * [violations] refuses a main source directory outside its module's own folder, so no module compiles another's code
 * as its own and gets round the rules on its dependencies. A test's sources may be shared; they are not main code.
 */
class MainSources(val sources: Map<String, Set<String>>) {
    /** The rule the directories break, with each directory that breaks it; none when every one is its module's own. */
    val violations: List<String> = sources
        .flatMap { (module, directories) ->
            directories.filterNot { Path.of(it).normalize().startsWith(Path.of(module)) }.map { "$module <- $it" }
        }
        .sorted()
        .let { outside ->
            if (outside.isEmpty()) emptyList() else listOf("A module's main code may come only from its own folder: " + outside.joinToString("; "))
        }
}
