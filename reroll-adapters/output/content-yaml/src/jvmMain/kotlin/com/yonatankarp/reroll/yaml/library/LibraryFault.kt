package com.yonatankarp.reroll.yaml.library

/** Something wrong with the [book] a rules plugin ships, told of its [file], a path of the storage, in a [message]. */
data class LibraryFault(val book: String, val file: String, val message: String)
