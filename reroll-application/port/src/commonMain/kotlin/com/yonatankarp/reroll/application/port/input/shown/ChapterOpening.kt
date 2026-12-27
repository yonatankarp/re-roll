package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.application.port.input.picture.PicturePath

/** A chapter's title page as it is shown: its picture under the adventure's title and over the scene's. */
data class ChapterOpening(val chapter: String, val picture: PicturePath, val adventureTitle: String, val sceneTitle: String)
