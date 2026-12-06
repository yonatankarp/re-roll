package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

class D6Encounter(override val id: Encounter.Id, foes: List<ContentId>) : Encounter {
    val foes: List<ContentId> = foes.toList()

    init {
        require(this.foes.isNotEmpty()) { "Encounter $id needs a foe" }
    }
}
