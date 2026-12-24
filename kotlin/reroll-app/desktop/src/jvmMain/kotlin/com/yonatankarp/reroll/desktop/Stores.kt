package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.output.ContentInstaller
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.usecase.AddStoreService
import com.yonatankarp.reroll.application.usecase.ForgetTokenService
import com.yonatankarp.reroll.application.usecase.InstallPackageService
import com.yonatankarp.reroll.application.usecase.ListStoresService
import com.yonatankarp.reroll.application.usecase.RemoveStoreService
import com.yonatankarp.reroll.github.store.GitHubStore
import com.yonatankarp.reroll.github.store.KeptTokens
import com.yonatankarp.reroll.github.store.StoreInstallsFile
import com.yonatankarp.reroll.github.store.StoreListFile
import com.yonatankarp.reroll.github.store.SystemKeychain
import com.yonatankarp.reroll.ui.store.StoreCases
import java.nio.file.Path

/**
 * The Store's use cases: the player's stores kept in [file], read from GitHub, their tokens in the system's keychain;
 * each package installed by [installer] into the player's content folder, kept in [installs] as from its store, and
 * told whether it is in the game by what [content] holds.
 */
internal fun storeCases(file: Path, installs: Path, installer: ContentInstaller, content: ContentSource): StoreCases {
    val list = StoreListFile(file)
    val tokens = KeptTokens(SystemKeychain())
    val shelves = GitHubStore()
    val installed = StoreInstallsFile(installs)
    return StoreCases(
        ListStoresService(list, tokens, shelves, installed, content),
        AddStoreService(list, tokens),
        ForgetTokenService(tokens),
        RemoveStoreService(list, tokens),
        InstallPackageService(list, tokens, shelves, installed, installer, content),
    )
}
