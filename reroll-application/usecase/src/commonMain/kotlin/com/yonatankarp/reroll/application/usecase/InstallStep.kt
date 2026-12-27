package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.IndexedPackage

/** A package to install, [pkg], and the store [repo] it comes from. */
internal data class InstallStep(val repo: StoreRepo, val pkg: IndexedPackage)
