package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value

/** What a book's light gear needs of the rules it requires. */
interface LightRules {
    /** The item of the rules named [name], by its slug, that sheds light or kindles it, as its file writes it; null where none. */
    fun light(name: String): Value.Mapping?

    /** The name of the item [id] names, or null where the rules hold none. */
    fun nameOf(id: String): String?
}
