package com.yonatankarp.reroll.ui.store

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.StoreRepo

/** Where the Store's presses and writing go: each a call its holder answers, none where a test gives none. */
class StoreIntents(
    val open: (StoreRepo) -> Unit = {},
    val openAdding: () -> Unit = {},
    val backToList: () -> Unit = {},
    val writeRepo: (String) -> Unit = {},
    val writeToken: (String) -> Unit = {},
    val add: () -> Unit = {},
    val useToken: (StoreRepo) -> Unit = {},
    val forgetToken: (StoreRepo) -> Unit = {},
    val askToRemove: (StoreRepo) -> Unit = {},
    val keep: () -> Unit = {},
    val remove: () -> Unit = {},
    val install: (StoreRepo, PackageId) -> Unit = { _, _ -> },
    val retry: () -> Unit = {},
) {
    constructor(holder: StoreHolder) : this(
        holder::open, holder::openAdding, holder::backToList, holder::writeRepo, holder::writeToken, holder::add,
        holder::useToken, holder::forgetToken, holder::askToRemove, holder::keep, holder::remove, holder::install, holder::retry,
    )
}
