package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave

/** Lists [saves] as they are given. */
internal class Listing(private val saves: List<ListedSave> = emptyList()) : ListSaves {
    override fun invoke(playing: Session?): List<ListedSave> = saves
}
