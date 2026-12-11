package com.yonatankarp.reroll.tools.architecture

import java.io.File

/**
 * Each architecture rule [modules] under [root] break, in their main code ([PackageGraph]) and their build files
 * ([ModuleGraph]); none when they keep every rule.
 */
fun violations(root: File, modules: List<String>): List<String> =
    packageGraph(root, modules).violations +
        ModuleGraph(modules.associateWith { root.resolve(it).resolve("build.gradle.kts").readText() }).violations
