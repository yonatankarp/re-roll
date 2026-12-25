package com.yonatankarp.reroll.ui.store

import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.ui.frame.Notice

/** What the Store shows. */
sealed interface StoreScreen {
    /** The stores are still being read. */
    data object Listing : StoreScreen

    /**
     * The stores could not be listed, for what [notice] tells the player, who may try again; [attempt] counts the tries
     * again before it, so a try that fails again is told again.
     */
    data class Failed(val notice: Notice, val attempt: Int = 0) : StoreScreen

    /**
     * The player's [stores], in the order added; the [page] the player opened, none on a phone's list; what is written
     * in the repository's field ([repo]) and the token's ([token]), and why the last of them added nothing ([refusal]);
     * what the player is told of the last thing done ([told]), or why it went wrong ([failure]); the store the player is
     * asked whether to remove ([removing]); the package being installed ([installing]); and whether a change is being
     * made now ([busy]), while none other is.
     */
    data class Listed(
        val stores: List<ListedStore>,
        val page: StorePage? = null,
        val repo: String = "",
        val token: String = "",
        val refusal: FieldRefusal? = null,
        val told: String? = null,
        val failure: Notice? = null,
        val removing: StoreRepo? = null,
        val installing: PackageId? = null,
        val busy: Boolean = false,
    ) : StoreScreen {
        /** The page a desktop shows beside the list: the one opened, else the first store, else the form to add one. */
        val shown: StorePage
            get() = page ?: stores.firstOrNull()?.let { StorePage.Opened(it.repo) } ?: StorePage.Adding

        /** The store [shown], if it is one still listed. */
        val opened: ListedStore?
            get() = (shown as? StorePage.Opened)?.let { opened -> stores.firstOrNull { it.repo == opened.repo } }
    }
}
