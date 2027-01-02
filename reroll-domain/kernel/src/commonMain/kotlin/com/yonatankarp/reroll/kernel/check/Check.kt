package com.yonatankarp.reroll.kernel.check

import com.yonatankarp.reroll.kernel.content.ContentId

/** What a scene's check choice asks the system to resolve. */
interface Check {
    /** The content it names, in the order it names it: what must be there for it to be resolved. */
    val references: List<ContentId>
}
