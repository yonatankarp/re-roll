package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.store.AddStore
import com.yonatankarp.reroll.application.port.input.store.ForgetToken
import com.yonatankarp.reroll.application.port.input.store.InstallPackage
import com.yonatankarp.reroll.application.port.input.store.ListStores
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageInstalled
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.PackageStatus
import com.yonatankarp.reroll.application.port.input.store.RemoveStore
import com.yonatankarp.reroll.application.port.input.store.StoreAdded
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.ui.store.StoreCases
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** The old road's press's store, private, offering three packages. */
val TALES = StoreRepo.of("oldroad-press/tales")

/** The lantern guild's store of maps, public, offering two. */
val MAPS = StoreRepo.of("lantern-guild/maps")

/** The mere's press's private store, whose token GitHub refuses. */
val PRIVATE_TALES = StoreRepo.of("mere-press/private-tales")

/** The tales' adventure, not installed yet. */
val LANTERN_ROAD = PackageId.of("lantern-road")

/** The tales' maps, installed. */
val HOLLOWMERE_MAPS = PackageId.of("hollowmere-maps")

/** The tales' rules, installed, of which the store has packed a newer zip. */
val OLD_ROAD_RULES = PackageId.of("old-road-rules")

/**
 * The tales' store as the Store lists it: three packages, one to install, one installed and one to update, its token in
 * the keychain.
 */
val talesListed = ListedStore(
    TALES,
    TokenKept.InKeychain,
    StoreOffer.Read(
        listOf(
            OfferedPackage(LANTERN_ROAD, "The Lantern Road", listOf(PackageKind.Adventure), 14L * 1024 * 1024, PackageStatus.Install),
            OfferedPackage(HOLLOWMERE_MAPS, "Hollowmere Maps", listOf(PackageKind.Art), 32L * 1024 * 1024, PackageStatus.Installed),
            OfferedPackage(OLD_ROAD_RULES, "Old Road Rules", listOf(PackageKind.Rules), 1258291, PackageStatus.Update),
        ),
    ),
)

/** The maps' store as the Store lists it: two packages to install, no token. */
val mapsListed = ListedStore(
    MAPS,
    TokenKept.None,
    StoreOffer.Read(
        listOf(
            OfferedPackage(PackageId.of("hollowmere-by-night"), "Hollowmere by Night", listOf(PackageKind.Art), 9L * 1024 * 1024, PackageStatus.Install),
            OfferedPackage(
                PackageId.of("lantern-road-maps"), "The Lantern Road's Maps", listOf(PackageKind.Art, PackageKind.Library), 512L * 1024,
                PackageStatus.Install,
            ),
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
 * token forgotten leaves it with none. A package installed comes out as [installs] says, or installed alone, and is
 * then listed as installed. While [broken], listing throws, and while [refusing], every change does; while [holding],
 * an install waits until [letGo] or the tests' patience runs out.
 */
class Storeroom(
    vararg listed: ListedStore,
    private val offers: Map<StoreRepo, StoreOffer> = emptyMap(),
    private val keptAs: TokenKept = TokenKept.InKeychain,
    private val installs: Map<PackageId, PackageInstalled> = emptyMap(),
) {
    private val gate = CountDownLatch(1)
    var stores: List<ListedStore> = listed.toList()
        private set
    var broken = false
    var refusing = false
    var holding = false

    /** Each package installed, with the store it came from, in order. */
    val installed = mutableListOf<Pair<StoreRepo, PackageId>>()

    /** Lets an install held go on. */
    fun letGo() = gate.countDown()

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
        object : InstallPackage {
            override fun invoke(repo: StoreRepo, pkg: PackageId): PackageInstalled = changing { install(repo, pkg) }
        },
    )

    private fun install(repo: StoreRepo, pkg: PackageId): PackageInstalled {
        if (holding) gate.await(PATIENCE, TimeUnit.MILLISECONDS)
        installed += repo to pkg
        installs[pkg]?.let { return it }
        var title = pkg.value
        stores = stores.map { store ->
            val offer = store.offer
            if (store.repo != repo || offer !is StoreOffer.Read) return@map store
            store.copy(
                offer = StoreOffer.Read(
                    offer.packages.map { if (it.id == pkg) it.copy(status = PackageStatus.Installed).also { installed -> title = installed.title } else it },
                ),
            )
        }
        return PackageInstalled.Installed(listOf(title))
    }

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
