package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId

/** A check the rule system would not read, standing in for itself so the rest of its choice is checked. */
internal data object Unchecked : Check {
    override val references: List<ContentId> get() = emptyList()
}
