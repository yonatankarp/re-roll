package com.yonatankarp.reroll.kernel.content

import com.yonatankarp.reroll.kernel.ContentId

/** One kind of entry a system reads. [idPrefix] is the kind part its entries' ids carry. */
class ContentKind(val idPrefix: String) {
    init {
        require(ContentId.KIND.matches(idPrefix)) { "No content id can have the kind \"$idPrefix\"" }
    }
}
