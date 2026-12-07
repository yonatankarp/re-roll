package com.yonatankarp.reroll.ui.frame

import kotlinx.serialization.Serializable

/** The screens the frame moves between, each a type the navigation library knows it by. */
@Serializable
sealed interface Route {
    /** The menu's shelf of adventures. */
    @Serializable
    data object Shelf : Route
}
