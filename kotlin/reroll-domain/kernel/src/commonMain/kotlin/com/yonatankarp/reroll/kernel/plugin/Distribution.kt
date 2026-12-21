package com.yonatankarp.reroll.kernel.plugin

/** Whether a plugin may be passed on, written as [word]: [Private] content is not redistributable. */
enum class Distribution(val word: String) {
    Shipped("shipped"),
    Private("private"),
}
