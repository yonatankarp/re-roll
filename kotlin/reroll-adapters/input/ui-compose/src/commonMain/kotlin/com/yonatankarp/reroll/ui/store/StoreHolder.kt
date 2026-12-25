package com.yonatankarp.reroll.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageInstalled
import com.yonatankarp.reroll.application.port.input.store.StoreAdded
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.SOMETHING_WRONG
import com.yonatankarp.reroll.ui.frame.told
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds the Store's [screen]: [StoreScreen.Listing] at first, then the stores [cases] lists, each with what it offers.
 * The player opens a store's page or the form to add one, writes a repository and a token, and adds the store; adds a
 * new token to a store that has one refused or none; forgets a store's token; removes a store once a letter has
 * asked; and installs a package, with what it needs, telling what went in or why it stopped. After each change the stores are listed again, the page following it (the store added, or the list once one
 * is removed), and the player told what came of it where the page does not show it. While a change is made, no other
 * is taken. Each call is in [scope], on [worker], off the thread that draws; where listing throws, the Store has failed
 * until the player tries again ([retry]); where a change throws, it is told as gone wrong and the stores are kept.
 */
class StoreHolder(
    private val cases: StoreCases,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
    private val device: String = COMPUTER,
) : ViewModel(scope) {
    private val shown = MutableStateFlow<StoreScreen>(StoreScreen.Listing)
    private var attempts = 0

    val screen: StateFlow<StoreScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch { list() }
    }

    /** Lists the stores afresh once listing them has failed; a second press while they are listed does nothing. */
    fun retry() {
        if (shown.value !is StoreScreen.Failed) return
        attempts++
        shown.value = StoreScreen.Listing
        viewModelScope.launch { list() }
    }

    /** Opens the page of the store [repo]. */
    fun open(repo: StoreRepo) {
        turnTo(StorePage.Opened(repo))
    }

    /** Opens the form a store is added with. */
    fun openAdding() {
        turnTo(StorePage.Adding)
    }

    /** Goes back from a page to the list of stores, where a phone shows them apart. */
    fun backToList() {
        turnTo(null)
    }

    /** Writes [text] in the repository's field. */
    fun writeRepo(text: String) {
        listed { it.copy(repo = text, refusal = it.refusal.takeUnless { refusal -> refusal == FieldRefusal.NotARepo }) }
    }

    /** Writes [text] in the token's field. */
    fun writeToken(text: String) {
        listed { it.copy(token = text, refusal = it.refusal.takeUnless { refusal -> refusal == FieldRefusal.NotAToken }) }
    }

    /** Adds the store written, with the token written, and opens its page; or says why neither field could be read. */
    fun add() {
        val screen = idle() ?: return
        adding(screen.repo, screen.token)
    }

    /** Keeps the token written for the store [repo], which has one refused or none. */
    fun useToken(repo: StoreRepo) {
        val screen = idle() ?: return
        if (screen.token.isBlank()) return
        adding(repo.value, screen.token)
    }

    /** Forgets the token kept for the store [repo]. */
    fun forgetToken(repo: StoreRepo) {
        idle() ?: return
        working {
            cases.forget(repo)
            TOKEN_FORGOTTEN
        }
    }

    /** Asks whether to remove the store [repo]. */
    fun askToRemove(repo: StoreRepo) {
        listed { if (it.busy) it else it.copy(removing = repo) }
    }

    /** Keeps the store asked about. */
    fun keep() {
        listed { it.copy(removing = null) }
    }

    /** Removes the store asked about, its token forgotten, and goes back to the list. */
    fun remove() {
        val repo = idle()?.removing ?: return
        listed { it.copy(removing = null, page = null) }
        working {
            cases.remove(repo)
            "$repo removed."
        }
    }

    /** Installs the package [pkg] of the store [repo], with the packages it needs, and tells what came of it. */
    fun install(repo: StoreRepo, pkg: PackageId) {
        idle() ?: return
        listed { it.copy(installing = pkg) }
        working {
            when (val installed = cases.install(repo, pkg)) {
                is PackageInstalled.Installed -> "${installed.titles.joinToString(", ")} installed."
                is PackageInstalled.Refused ->
                    if (installed.titles.isEmpty()) installed.said
                    else "${installed.said} ${installed.titles.joinToString(", ")} installed before it stopped."
            }
        }
    }

    private fun adding(repo: String, token: String) {
        listed { it.copy(busy = true, told = null, failure = null) }
        viewModelScope.launch {
            val added = told({ said ->
                gaveUp(said)
                return@launch
            }) { withContext(worker) { cases.add(repo, token) } }
            when (added) {
                StoreAdded.NotARepo -> listed { it.copy(refusal = FieldRefusal.NotARepo, busy = false) }
                StoreAdded.NotAToken -> listed { it.copy(refusal = FieldRefusal.NotAToken, busy = false) }
                is StoreAdded.Added -> {
                    val told = when (added.token) {
                        TokenKept.UntilClosed -> noKeychain(device)
                        TokenKept.None, TokenKept.InKeychain -> null
                    }
                    listed { it.copy(page = StorePage.Opened(added.repo), repo = "", token = "", refusal = null) }
                    list(told)
                }
            }
        }
    }

    // A change made on the worker, then the stores listed again and the player told [work]'s words.
    private fun working(work: () -> String) {
        listed { it.copy(busy = true, told = null, failure = null) }
        viewModelScope.launch {
            val said = told({ said ->
                gaveUp(said)
                return@launch
            }) { withContext(worker) { work() } }
            list(said)
        }
    }

    private fun gaveUp(said: String) {
        listed { it.copy(failure = Notice(SOMETHING_WRONG, listOf(said)), installing = null, busy = false) }
    }

    /** Lists the stores, keeping the page opened while its store is still listed, and tells the player [said]. */
    private suspend fun list(said: String? = null) {
        val stores = told({ said ->
            shown.value = StoreScreen.Failed(Notice(SOMETHING_WRONG, listOf(said)), attempts)
            return
        }) {
            withContext(worker) { cases.list() }
        }
        shown.update { screen ->
            when (screen) {
                StoreScreen.Listing, is StoreScreen.Failed -> StoreScreen.Listed(stores)
                is StoreScreen.Listed -> screen.copy(stores = stores, page = screen.page.keptAmong(stores), told = said, installing = null, busy = false)
            }
        }
    }

    private fun StorePage?.keptAmong(stores: List<ListedStore>): StorePage? = when (this) {
        null, StorePage.Adding -> this
        is StorePage.Opened -> takeIf { stores.any { it.repo == repo } }
    }

    // A page turned to clears what was written for the last and what the player was told of it.
    private fun turnTo(page: StorePage?) {
        listed { it.copy(page = page, token = "", refusal = null, told = null, failure = null) }
    }

    private fun idle(): StoreScreen.Listed? = (shown.value as? StoreScreen.Listed)?.takeIf { !it.busy }

    private fun listed(change: (StoreScreen.Listed) -> StoreScreen.Listed) {
        shown.update { screen ->
            when (screen) {
                StoreScreen.Listing, is StoreScreen.Failed -> screen
                is StoreScreen.Listed -> change(screen)
            }
        }
    }
}

/** What the player is told when a token is kept only until the game closes, said of this [device]. */
internal fun noKeychain(device: String): String =
    "This $device has no keychain the game can use, so the token is kept only until the game closes."

/** What the player is told once a store's token is forgotten. */
internal const val TOKEN_FORGOTTEN = "Its token is forgotten."
