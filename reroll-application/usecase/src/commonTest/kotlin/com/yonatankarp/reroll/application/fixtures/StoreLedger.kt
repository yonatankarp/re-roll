package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.StoreList

/** A list of stores held in memory, starting with [kept]. */
internal class StoreLedger(kept: List<StoreRepo> = emptyList()) : StoreList {
    var kept: List<StoreRepo> = kept
        private set

    override fun repos(): List<StoreRepo> = kept

    override fun keep(repos: List<StoreRepo>) {
        kept = repos.toList()
    }
}
