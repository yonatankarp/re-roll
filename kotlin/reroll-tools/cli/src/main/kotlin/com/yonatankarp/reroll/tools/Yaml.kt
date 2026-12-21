package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.yaml.document.documentOf
import java.nio.file.Path
import kotlin.io.path.readText

/** What [file] holds, in YAML or JSON. */
internal fun yamlDocument(file: Path): Any? = try {
    documentOf(file.readText())
} catch (failed: Exception) {
    throw ToolError("$file can't be read: ${failed.message?.lineSequence()?.first()}")
}

/** The map [file] holds. */
internal fun yamlMap(file: Path): Map<*, *> = yamlDocument(file) as? Map<*, *> ?: throw ToolError("$file doesn't hold a map")
