package com.yonatankarp.reroll.tools.architecture

import java.io.File

/**
 * Each architecture rule [modules] under [root] break, in their main code ([PackageGraph]) and in the project
 * dependencies Gradle holds for it, written to [edges] by the `moduleEdges` task ([ModuleGraph]); none when they keep
 * every rule.
 */
fun violations(root: File, modules: List<String>, edges: File): List<String> =
    packageGraph(root, modules).violations + ModuleGraph(moduleEdges(edges.readText())).violations
