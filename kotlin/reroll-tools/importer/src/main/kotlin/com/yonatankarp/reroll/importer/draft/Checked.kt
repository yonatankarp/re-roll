package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/** What a rule system makes of an encoding written ahead of time: the encoding it takes, or each problem with it. */
sealed interface Checked {
    class Passed(val encoding: Value) : Checked

    class Rejected(problems: List<Problem>) : Checked {
        val problems: List<Problem> = problems.toList()
    }

    /** A problem with an encoding, and the [path] of the part of it the problem is about, empty for the whole or its text. */
    data class Problem(val message: String, val path: String = "")
}
