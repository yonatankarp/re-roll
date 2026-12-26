package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.creation.CreationStep
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme

/**
 * The step [creation] of making a hero drawn at [width] in the book's look, scrolled as the page scrolls it, the ways
 * in looked at as [making] says, each answer pressed sent to [onPick], each look among the ways in to [onLook] and each
 * pick's details asked for to [onDetails], a name given to [onName] and Undo, offered where [undoable], to [onUndo]; a
 * name typed is kept here, as the game screen's holder keeps it; a ready hero's portrait is drawn from [pictures].
 */
@Composable
fun aCreationStep(
    creation: Creation,
    making: Making = Making.AllWaysIn,
    width: WidthClass = WidthClass.Desktop,
    onPick: (Option.Id) -> Unit = {},
    onLook: (Making) -> Unit = {},
    onDetails: (Creation.Choice) -> Unit = {},
    undoable: Boolean = false,
    onName: (String, Option.Id?) -> Unit = { _, _ -> },
    onUndo: () -> Unit = {},
    pictures: Map<PicturePath, ImageBitmap> = emptyMap(),
) = BookTheme {
    var typed by remember(creation) { mutableStateOf<String?>(null) }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        CreationStep(creation, making, width, undoable, typed, onPick, onName, { typed = it }, onLook, onDetails, onUndo, pictures)
    }
}
