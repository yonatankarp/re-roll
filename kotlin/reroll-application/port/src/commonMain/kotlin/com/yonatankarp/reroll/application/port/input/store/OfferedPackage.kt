package com.yonatankarp.reroll.application.port.input.store

/** A package a store offers: its [title], the [kinds] of content it brings, each once, and its [size] in bytes. */
data class OfferedPackage(val title: String, val kinds: List<PackageKind>, val size: Long) {
    init {
        require(size >= 0) { "A package's size is never negative" }
    }
}
