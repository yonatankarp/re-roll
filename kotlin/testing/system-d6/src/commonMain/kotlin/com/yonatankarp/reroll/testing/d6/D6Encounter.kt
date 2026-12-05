package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.Encounter
import com.yonatankarp.reroll.kernel.system.EncounterId

class D6Encounter(override val id: EncounterId, foes: List<ContentId>) : Encounter {
    val foes: List<ContentId> = foes.toList()

    init {
        require(this.foes.isNotEmpty()) { "Encounter $id needs a foe" }
    }
}
