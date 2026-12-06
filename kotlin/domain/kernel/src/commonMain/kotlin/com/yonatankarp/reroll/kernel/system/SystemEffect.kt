package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.content.ContentId

/** Something a story can make a system do. */
interface SystemEffect {
    /** The content it names, in the order it names it: what must be there for it to happen. */
    val references: List<ContentId>
}
