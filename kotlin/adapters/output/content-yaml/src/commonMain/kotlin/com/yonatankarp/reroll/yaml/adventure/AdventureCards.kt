package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.PicturePath
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.text

/**
 * The card of the adventure [id], from what its `adventure.yaml` says of it, [info], null when there is no such file
 * or it is no YAML, and its [cover]. Only the title, blurb and levels are read, so an adventure that cannot be played
 * keeps its card on the menu, and its saves stay in reach. A file that is not a map, with a title of text, and a
 * blurb and levels of text where it has them, gives a card of the id alone. A blank title is the id; a blank blurb or
 * levels, none.
 */
internal fun cardOf(id: PluginId, info: Yaml?, cover: PicturePath?): AdventureCard {
    val said = info?.mapping()
    val title = said?.get("title")?.text()
    val blurb = said?.get("blurb")
    val levels = said?.get("levels")
    val read = title != null && (blurb == null || blurb.text() != null) && (levels == null || levels.text() != null)
    return if (read) {
        AdventureCard(id, title.ifBlank { id.value }, blurb?.text()?.ifBlank { null }, levels?.text()?.ifBlank { null }, cover)
    } else {
        AdventureCard(id, id.value, null, null, cover)
    }
}
