package com.yonatankarp.reroll.kernel.system

data class Option(val id: OptionId, val label: String) {
    init {
        require(label.isNotBlank()) { "Option $id needs a label" }
    }
}
