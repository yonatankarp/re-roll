package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/** What every entry writes before its kind's own keys, as [base] keeps it: its [id], what it [replaces] and its [library] headings. */
internal data class Base(val id: ContentId?, val replaces: ContentId?, val library: List<String>)

/**
 * What every entry may write before its kind's own keys: its id, what it replaces and the library headings it describes,
 * each `<book>/<section id>`, kept; the entry it plays as and an older edition's entry it reprints, each checked and not
 * kept, since the reader has filled an entry that plays as another already and nothing the rules play reads a reprint.
 */
internal fun Keys.base(): Base {
    val id = required("id", Values.contentId)
    val replaces = optional("replaces", Values.contentId)
    optional("playsAs", Values.contentId)
    optional("reprint", Values.contentId)
    val library = optional("library", Values.list(Values.text))
    return Base(id, replaces, library.orEmpty())
}
