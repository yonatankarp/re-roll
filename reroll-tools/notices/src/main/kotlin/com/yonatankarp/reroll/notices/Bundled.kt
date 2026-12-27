package com.yonatankarp.reroll.notices

/** Third-party work the game carries whose licence texts go with it: its [name], [licence] (SPDX), [source] and [texts]. */
data class Bundled(val name: String, val licence: String, val source: String, val texts: List<String>)
