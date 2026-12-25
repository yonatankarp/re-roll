package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.platform.UriHandler

/** The system's opener of web addresses, which opens none and keeps each address it is asked to open, in order. */
class OpenedAddresses : UriHandler {
    val opened = mutableListOf<String>()

    override fun openUri(uri: String) {
        opened += uri
    }
}
