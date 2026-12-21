package com.yonatankarp.reroll.tools.architecture

/** A main source file of package [name] under the root package, with [body] after its package line. */
fun aSourceFile(name: String, body: String): String = "package $ROOT.$name\n\n$body\n"
