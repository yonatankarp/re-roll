package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.look.resources.Res

/** The bytes of the game's own sound named [name], an Ogg Opus file that comes with the game. */
suspend fun gameSound(name: String): ByteArray = Res.readBytes("files/sounds/$name.ogg")
