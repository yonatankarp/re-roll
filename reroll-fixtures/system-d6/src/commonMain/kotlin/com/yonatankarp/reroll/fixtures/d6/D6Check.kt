package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId

data class D6Check(val risk: Risk) : Check {
    override val references: List<ContentId> get() = emptyList()
}
