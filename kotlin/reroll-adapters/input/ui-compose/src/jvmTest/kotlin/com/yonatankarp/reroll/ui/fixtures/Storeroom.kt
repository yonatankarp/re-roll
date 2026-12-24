package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.store.AddStore
import com.yonatankarp.reroll.application.port.input.store.ForgetToken
import com.yonatankarp.reroll.application.port.input.store.ListStores
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.RemoveStore
import com.yonatankarp.reroll.application.port.input.store.StoreAdded
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.ui.store.StoreCases

/** The old road's press's store, private, offering three packages. */
val TALES = StoreRepo.of("oldroad-press/tales")

/** The lantern guild's store of maps, public, offering two. */
val MAPS = StoreRepo.of("lantern-guild/maps")

/** The mere's press's private store, whose token GitHub refuses. */
val PRIVATE_TALES = StoreRepo.of("mere-press/private-tales")

/** The tales' store as the Store lists it: three packages, its token in the keychain. */
val talesListed = ListedStore(
    TALES,
    TokenKept.InKeychain,
    StoreOffer.Read(
        listOf(
            OfferedPackage("The Lantern Road", listOf(PackageKind.Adventure), 14L * 1024 * 1024),
            OfferedPackage("Hollowmere Maps", listOf(PackageKind.Art), 32L * 1024 * 1024),
            OfferedPackage("Old Road Rules", listOf(PackageKind.Rules), 1258291),
        ),
    ),
)

/** The maps' store as the Store lists it: two packages, no token. */
val mapsListed = ListedStore(
    MAPS,
    TokenKept.None,
    StoreOffer.Read(
        listOf(
            OfferedPackage("Hollowmere by Night", listOf(PackageKind.Art), 9L * 1024 * 1024),
            OfferedPackage("The Lantern Road's Maps", listOf(PackageKind.Art, PackageKind.Library), 512L * 1024),
        ),
    ),
)

/** The private tales' store as the Store lists it: its token refused. */
val privateTalesListed = ListedStore(
    PRIVATE_TALES,
    TokenKept.InKeychain,
    StoreOffer.Unread("GitHub refused the token for mere-press/private-tales.", tokenRefused = true),
)

/**
 * The player's stores held in memory, starting with [listed]: a store added is offered as [offers] says, or nothing;
 * a token is kept as [keptAs] says, and a token written for a store whose token was refused makes it read. A store's
 * token forgotten leaves it with none. While [broken], listing throws, and while [refusing], every change does.
 */
class Storeroom(
    vararg listed: ListedStore,
    private val offers: Map<StoreRepo, StoreOffer> = emptyMap(),
    private val keptAs: TokenKept = TokenKept.InKeychain,
) {
    var stores: List<ListedStore> = listed.toList()
        private set
    var broken = false
    var refusing = false

    val cases: StoreCases = StoreCases(
        object : ListStores {
            override fun invoke(): List<ListedStore> = if (broken) error("The stores' file can't be read") else stores
        },
        object : AddStore {
            override fun invoke(repo: String, token: String): StoreAdded = changing { add(repo, token) }
        },
        object : ForgetToken {
            override fun invoke(repo: StoreRepo) = changing { stores = stores.map { if (it.repo == repo) it.copy(token = TokenKept.None) else it } }
        },
        object : RemoveStore {
            override fun invoke(repo: StoreRepo) = changing { stores = stores.filterNot { it.repo == repo } }
        },
    )

    private fun add(repo: String, token: String): StoreAdded {
        val store = StoreRepo.parse(repo) ?: return StoreAdded.NotARepo
        if (token.any { it == ' ' }) return StoreAdded.NotAToken
        val kept = if (token.isBlank()) TokenKept.None else keptAs
        val listed = stores.firstOrNull { it.repo == store }
        stores = if (listed == null) {
            stores + ListedStore(store, kept, offers[store] ?: StoreOffer.Read(emptyList()))
        } else {
            stores.map { if (it.repo == store) it.copy(token = kept, offer = offers[store] ?: it.offer) else it }
        }
        return StoreAdded.Added(store, kept)
    }

    private fun <T> changing(change: () -> T): T = if (refusing) error("The keychain refused") else change()
}
