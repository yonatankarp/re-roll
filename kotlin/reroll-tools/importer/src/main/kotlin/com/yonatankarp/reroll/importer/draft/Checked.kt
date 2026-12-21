package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/** What a rule system makes of an encoding written ahead of time: the encoding it takes, or each problem with it. */
sealed interface Checked {
    class Passed(val encoding: Value) : Checked

    class Rejected(problems: List<String>) : Checked {
        val problems: List<String> = problems.toList()
    }
}
