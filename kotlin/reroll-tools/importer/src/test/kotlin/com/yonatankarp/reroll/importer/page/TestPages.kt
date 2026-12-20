package com.yonatankarp.reroll.importer.page

import java.io.File

/** A page written for the importer's tests, under the repository's `kotlin/testing/importer/pages`, by its file name. */
fun testPage(name: String): String =
    File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages/$name").readText()
