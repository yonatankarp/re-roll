package com.yonatankarp.reroll.importer.approve

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.same
import com.yonatankarp.reroll.importer.yaml.Rewrite
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText

/**
 * A rewrite made up for the tests: the merged entry printed whole as a rules file, or unchanged where it is the entry
 * the file holds. A file written plainly comes out as a rewrite that keeps comments would leave it.
 */
fun reprinting(text: String, merged: Value?): Rewrite {
    val current = (readYamlValue(text) as? Value.Sequence)?.items?.firstOrNull()
    return if (same(current, merged)) Rewrite.Unchanged else Rewrite.Rewritten(yamlText(Value.Sequence(listOfNotNull(merged))))
}
