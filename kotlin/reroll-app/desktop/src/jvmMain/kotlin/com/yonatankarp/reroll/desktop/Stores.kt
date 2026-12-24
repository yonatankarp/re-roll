package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.usecase.AddStoreService
import com.yonatankarp.reroll.application.usecase.ForgetTokenService
import com.yonatankarp.reroll.application.usecase.ListStoresService
import com.yonatankarp.reroll.application.usecase.RemoveStoreService
import com.yonatankarp.reroll.github.store.GitHubStore
import com.yonatankarp.reroll.github.store.KeptTokens
import com.yonatankarp.reroll.github.store.StoreListFile
import com.yonatankarp.reroll.github.store.SystemKeychain
import com.yonatankarp.reroll.ui.store.StoreCases
import java.nio.file.Path

/** The Store's use cases: the player's stores kept in [file], read from GitHub, their tokens in the system's keychain. */
internal fun storeCases(file: Path): StoreCases {
    val list = StoreListFile(file)
    val tokens = KeptTokens(SystemKeychain())
    return StoreCases(ListStoresService(list, tokens, GitHubStore()), AddStoreService(list, tokens), ForgetTokenService(tokens), RemoveStoreService(list, tokens))
}
