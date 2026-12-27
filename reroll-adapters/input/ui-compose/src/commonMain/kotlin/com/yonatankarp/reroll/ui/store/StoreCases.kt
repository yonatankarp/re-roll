package com.yonatankarp.reroll.ui.store

import com.yonatankarp.reroll.application.port.input.store.AddStore
import com.yonatankarp.reroll.application.port.input.store.ForgetToken
import com.yonatankarp.reroll.application.port.input.store.InstallPackage
import com.yonatankarp.reroll.application.port.input.store.ListStores
import com.yonatankarp.reroll.application.port.input.store.RemoveStore

/**
 * The use cases a game with a Store offers from its shelf: the player's stores [list]ed with what each offers, a store
 * added with its token ([add]), a store's token forgotten ([forget]), a store [remove]d, and a package of a store
 * installed with what it needs ([install]).
 */
class StoreCases(val list: ListStores, val add: AddStore, val forget: ForgetToken, val remove: RemoveStore, val install: InstallPackage)
