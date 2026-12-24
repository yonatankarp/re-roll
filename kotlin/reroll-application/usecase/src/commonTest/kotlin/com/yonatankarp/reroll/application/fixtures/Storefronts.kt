package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.StoreShelves

/** Stores whose shelves offer, to anyone, one package named for the token they were read with, or "no token". */
internal class Storefronts : StoreShelves {
    override fun offer(repo: StoreRepo, token: String?): StoreOffer =
        StoreOffer.Read(listOf(OfferedPackage("$repo with ${token ?: "no token"}", listOf(PackageKind.Adventure), 0)))
}
