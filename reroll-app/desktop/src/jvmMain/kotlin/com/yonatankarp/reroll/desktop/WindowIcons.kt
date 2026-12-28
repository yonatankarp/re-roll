package com.yonatankarp.reroll.desktop

import java.awt.Image
import java.awt.Taskbar
import java.awt.Window
import javax.imageio.ImageIO

/** The sizes the game's icon is bundled at for its window: the title bar's, the taskbar's and the switcher's. */
internal val WINDOW_ICON_SIZES = listOf(16, 32, 48, 256)

/** The game's icon at [size], from the desktop's own resources: a mark drawn for the small sizes, the full icon above. */
internal fun windowIcon(size: Int): Image =
    // Read through a class of the game's own, whose loader sees its resources; java.awt's is the platform's and does not.
    requireNotNull(ScreenRoom::class.java.getResource("/window-icon/$size.png")) { "no window icon at $size" }
        .let { requireNotNull(ImageIO.read(it)) { "the window icon at $size cannot be read" } }

/**
 * Gives the [window] the game's icon at every size, so the system shows the one that fits; and the Dock or taskbar too
 * where the system lets the game set it, as for a run from the checkout, which has no app bundle's icon.
 */
internal fun wearsTheIcon(window: Window) {
    val icons = WINDOW_ICON_SIZES.map(::windowIcon)
    window.iconImages = icons
    if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
        Taskbar.getTaskbar().iconImage = icons.last()
    }
}
