package com.yonatankarp.reroll.ui.update

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.frame.Letter
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook

/**
 * What [screen] tells of an update, over the shelf, as a letter: the update offered, how big its download is, Download
 * ([onInstall]) and Not now, which Esc and a press beside the letter are, which puts the update off ([onLater]); its
 * download page being opened, until Cancel, or Esc, stops it ([onCancel]), never a press beside it; or that the page is
 * open, or why it was not, put away by OK ([onLater]).
 */
@Composable
fun UpdateOffer(screen: UpdateScreen, onInstall: () -> Unit, onLater: () -> Unit, onCancel: () -> Unit) {
    when (screen) {
        UpdateScreen.Quiet -> Unit
        UpdateScreen.HandedOver -> Letter(
            "Download Re-roll",
            onLater,
            body = { Text(PAGE_OPENED, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge) },
        ) { first ->
            Spacer(Modifier.weight(1f))
            BookButton(OK, onLater, first, look = ButtonLook.Primary)
        }
        is UpdateScreen.Offered -> Letter(
            "Re-roll ${screen.update.version} is ready",
            onLater,
            body = {
                Text("Replace the game's folder with the new one. Your saved games are kept.", style = MaterialTheme.typography.bodyLarge)
                Text("${megabytes(screen.update.installer.size)} MB download", style = MaterialTheme.typography.bodyMedium)
            },
        ) { first ->
            BookButton(NOT_NOW, onLater, keycap = ESC)
            BookButton(DOWNLOAD, onInstall, first, look = ButtonLook.Primary)
        }
        is UpdateScreen.Installing -> Letter(
            "Opening the download page",
            onCancel,
            body = {
                Text(
                    "Opening the page of Re-roll ${screen.update.version}…",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            outsideDismisses = false,
        ) { first -> BookButton(CANCEL, onCancel, first, keycap = ESC) }
        is UpdateScreen.Refused -> Letter("Not updated", onLater, body = { NoticeLine(screen.notice) }) { first ->
            Spacer(Modifier.weight(1f))
            BookButton(OK, onLater, first, look = ButtonLook.Primary)
        }
    }
}

/** How many megabytes [bytes] make, to the nearest, and at least one. */
internal fun megabytes(bytes: Long): Long = ((bytes + MEGABYTE / 2) / MEGABYTE).coerceAtLeast(1)

private const val MEGABYTE = 1_000_000L

/** The answer that puts an update off. */
internal const val NOT_NOW = "Not now"

/** The answer that opens an update's download page. */
internal const val DOWNLOAD = "Download"

/** What is said once the download page is open. */
internal const val PAGE_OPENED = "The download page is open in your browser."

/** The button that stops an update being installed. */
internal const val CANCEL = "Cancel"

/** The button that puts away the notice of an update not installed. */
internal const val OK = "OK"
