package com.yonatankarp.reroll.tools.architecture

import java.io.File

/** Rewrites every generated file under the build's root, `args[0]`, for the modules in `args[1]`, comma-separated. */
fun main(args: Array<String>) {
    val root = File(args[0])
    val files = generate(root, args[1].split(","), architectureSettings)
    root.resolve(CLASSES).deleteRecursively()
    for ((path, text) in files) root.resolve(path).apply { parentFile.mkdirs() }.writeText(text)
}
