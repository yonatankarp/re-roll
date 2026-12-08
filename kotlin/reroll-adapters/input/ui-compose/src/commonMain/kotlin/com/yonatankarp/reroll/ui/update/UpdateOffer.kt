package com.yonatankarp.reroll.ui.update

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.DialogProperties
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook

/**
 * What [screen] tells of an update, over the shelf: the update offered, Not now the prominent answer, so putting the
 * question away puts the update off ([onLater]) and only Install installs it ([onInstall]); its installer being
 * fetched, until Cancel, or the dialog's own dismiss, stops it ([onCancel]), never a tap beside it; or why it was not
 * installed, put away by OK ([onLater]).
 */
@Composable
fun UpdateOffer(screen: UpdateScreen, onInstall: () -> Unit, onLater: () -> Unit, onCancel: () -> Unit) {
    when (screen) {
        UpdateScreen.Quiet, UpdateScreen.HandedOver -> Unit
        is UpdateScreen.Offered -> Confirmation(
            "Re-roll ${screen.update.version} is out. Install it now? The game closes while the installer runs.",
            keep = NOT_NOW, leave = INSTALL, onKeep = onLater, onLeave = onInstall,
        )
        is UpdateScreen.Installing -> AlertDialog(
            onDismissRequest = onCancel,
            confirmButton = { BookButton(CANCEL, onCancel) },
            text = {
                Text(
                    "Getting Re-roll ${screen.update.version}…",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            properties = DialogProperties(dismissOnClickOutside = false),
        )
        is UpdateScreen.Refused -> AlertDialog(
            onDismissRequest = onLater,
            confirmButton = { BookButton(OK, onLater, look = ButtonLook.Filled) },
            text = { NoticeLine(screen.notice) },
        )
    }
}

/** The answer that puts an update off. */
internal const val NOT_NOW = "Not now"

/** The answer that installs an update. */
internal const val INSTALL = "Install"

/** The button that stops an update being installed. */
internal const val CANCEL = "Cancel"

/** The button that puts away the notice of an update not installed. */
internal const val OK = "OK"
