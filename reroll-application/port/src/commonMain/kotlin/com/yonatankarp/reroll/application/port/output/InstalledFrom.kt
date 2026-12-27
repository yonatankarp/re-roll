package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.store.StoreRepo

/** Where a package was installed from: the store [repo], and the [sha256] of the zip installed. */
data class InstalledFrom(val repo: StoreRepo, val sha256: String)
