package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What every entry may write before its kind's own keys: its id and what it replaces, kept; the entry it plays as, an
 * older edition's entry it reprints, and the library headings it describes, each checked and not kept, since the reader
 * has filled an entry that plays as another already and nothing the rules play reads the others.
 */
internal fun Keys.base(): Pair<ContentId?, ContentId?> {
    val id = required("id", Values.contentId)
    val replaces = optional("replaces", Values.contentId)
    optional("playsAs", Values.contentId)
    optional("reprint", Values.contentId)
    optional("library", Values.list(Values.text))
    return id to replaces
}
