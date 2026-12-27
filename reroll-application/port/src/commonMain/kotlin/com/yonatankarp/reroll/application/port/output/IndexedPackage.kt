package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageKind

/**
 * A package as a store's store.json lists it: its [id], [title], the [kinds] of content it brings, each once, the
 * [file] its zip is in, the zip's [size] in bytes and [sha256], and the [plugins] it holds.
 */
data class IndexedPackage(
    val id: PackageId,
    val title: String,
    val kinds: List<PackageKind>,
    val file: String,
    val size: Long,
    val sha256: String,
    val plugins: List<IndexedPlugin>,
) {
    init {
        require(size >= 0) { "A package's size is never negative" }
    }
}
