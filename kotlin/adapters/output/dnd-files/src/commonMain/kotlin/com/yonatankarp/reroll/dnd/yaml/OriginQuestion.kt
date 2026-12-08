package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A question a species or a feat asks as a character is made, as its file holds it: one the rules can ask as written
 * ([Asked]: skills, or the ability its spells are cast with), one of features named by id ([Lineage]), or one of the
 * origin feats ([OriginFeat]), which the whole run's feats answer.
 */
sealed interface OriginQuestion {
    val references: List<ContentId>

    class Asked(val choice: OriginChoice) : OriginQuestion {
        override val references: List<ContentId> get() = emptyList()
    }

    class Lineage(val id: String, options: List<ContentId>) : OriginQuestion {
        val options: List<ContentId> = options.toList()

        override val references: List<ContentId> get() = options
    }

    class OriginFeat(val id: String) : OriginQuestion {
        override val references: List<ContentId> get() = emptyList()
    }
}
