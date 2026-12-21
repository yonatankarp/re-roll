package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.ui.frame.Notice

/** What the shelf tells of a folder of adventures, [root], that is a link to a folder elsewhere and so is never read, and how to have it read. */
internal fun linkedAway(root: String): Notice =
    Notice("Your $root folder is a link to a folder elsewhere, so its adventures aren't read. Copy the folder in instead of linking it.")
