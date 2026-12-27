package com.yonatankarp.reroll.application.port.input.store

/**
 * A package a store offers: its [id], its [title], the [kinds] of content it brings, each once, its [size] in bytes,
 * and whether it is in the game ([status]).
 */
data class OfferedPackage(
    val id: PackageId,
    val title: String,
    val kinds: List<PackageKind>,
    val size: Long,
    val status: PackageStatus,
) {
    init {
        require(size >= 0) { "A package's size is never negative" }
    }
}
