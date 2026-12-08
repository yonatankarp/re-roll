package com.yonatankarp.reroll.kernel.content

/**
 * One thing a plugin declares for a rule system to read. [replaces] is the entry it plays instead of, whoever asks
 * for that one by its id, and [references] are the entries it names, in the order it names them.
 */
interface ContentEntry {
    val id: ContentId
    val replaces: ContentId?
    val references: List<ContentId>
}
