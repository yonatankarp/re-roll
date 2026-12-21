package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.application.port.input.content.InstallZip
import com.yonatankarp.reroll.application.port.input.content.OpenContentFolder

/**
 * The use cases a game with a content folder offers on its shelf: the folder shown ([open]), and a zip the player picks
 * installed in it ([install]).
 */
class ContentCases(val open: OpenContentFolder, val install: InstallZip)
