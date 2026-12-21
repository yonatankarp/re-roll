package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * What a player picks an adventure by: its [id], its [title], a line or two about it, the [levels] it is written for
 * and its [cover], each of the last three only where the adventure has one. None of the words is blank.
 */
data class AdventureCard(
    val id: PluginId,
    val title: String,
    val blurb: String?,
    val levels: String?,
    val cover: PicturePath?,
) {
    init {
        require(title.isNotBlank()) { "Adventure $id needs a title" }
        require(blurb == null || blurb.isNotBlank()) { "Adventure $id has a blank blurb" }
        require(levels == null || levels.isNotBlank()) { "Adventure $id has blank levels" }
    }
}
