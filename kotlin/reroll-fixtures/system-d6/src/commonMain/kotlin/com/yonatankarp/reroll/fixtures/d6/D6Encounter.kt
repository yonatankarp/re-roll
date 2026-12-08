package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

class D6Encounter(override val id: Encounter.Id, foes: List<ContentId>) : Encounter {
    val foes: List<ContentId> = foes.toList()
    override val references: List<ContentId> get() = this.foes

    init {
        require(this.foes.isNotEmpty()) { "Encounter $id needs a foe" }
    }
}
