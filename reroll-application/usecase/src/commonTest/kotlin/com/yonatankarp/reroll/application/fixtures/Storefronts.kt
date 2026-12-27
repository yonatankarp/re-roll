package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.IndexedPackage
import com.yonatankarp.reroll.application.port.output.IndexedPlugin
import com.yonatankarp.reroll.application.port.output.StoreIndex
import com.yonatankarp.reroll.application.port.output.StoreShelves

/**
 * Stores whose lists are [stocked], one that is not offering one package named for the token it was read with, or "no
 * token", and those [unread] couldn't be read. A package's zip is its id written out, but those [failing], which
 * don't download. Every download is kept, with the token it was read with, in order.
 */
internal class Storefronts(
    private val stocked: Map<StoreRepo, List<IndexedPackage>> = emptyMap(),
    private val unread: Map<StoreRepo, StoreIndex.Unread> = emptyMap(),
    private val failing: Set<PackageId> = emptySet(),
) : StoreShelves {
    val downloads = mutableListOf<Pair<PackageId, String?>>()

    override fun index(repo: StoreRepo, token: String?): StoreIndex =
        unread[repo] ?: StoreIndex.Read(stocked[repo] ?: listOf(aPackage("named", title = "$repo with ${token ?: "no token"}")))

    override fun download(repo: StoreRepo, token: String?, pkg: IndexedPackage): Downloaded {
        downloads += pkg.id to token
        return if (pkg.id in failing) Downloaded.Failed("${pkg.title} didn't download.") else Downloaded.Zip(pkg.id.value.encodeToByteArray())
    }
}

/**
 * A package of a store's list, [id], titled [title] (its id unless given), an adventure of no size, whose zip's
 * SHA-256 is [sha256], holding [plugins].
 */
internal fun aPackage(
    id: String,
    title: String = id,
    sha256: String = PACKED,
    plugins: List<IndexedPlugin> = emptyList(),
) = IndexedPackage(PackageId.of(id), title, listOf(PackageKind.Adventure), "$id.zip", 0, sha256, plugins)

/** The SHA-256 of a package's zip as its store first packed it. */
internal const val PACKED = "1111111111111111111111111111111111111111111111111111111111111111"

/** The SHA-256 of a package's zip as its store packed it again, with new content. */
internal const val REPACKED = "2222222222222222222222222222222222222222222222222222222222222222"
