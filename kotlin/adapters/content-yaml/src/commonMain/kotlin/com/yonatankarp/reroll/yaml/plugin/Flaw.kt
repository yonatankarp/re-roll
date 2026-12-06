package com.yonatankarp.reroll.yaml.plugin

/** A [problem] with the value [at] a path of keys and places in lists, as `requires.0.version`; "" is all of it. */
data class Flaw(val at: String, val problem: Problem) {
    val message: String get() = if (at.isEmpty()) problem.message else "$at: ${problem.message}"
}
