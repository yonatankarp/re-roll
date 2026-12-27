package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * The phone's leather bar at its foot during a run, for moving about the game, never for acting in it: Story, the page
 * with nothing over it; Party and Journal, their drawers; while a fight goes on, Map, its board alone; and More, what
 * the wider bar has beside them, resting and saving. The one in view is gold under a gold rule, and pressing another
 * goes there.
 */
@Composable
fun BottomBar(game: GameBar) {
    val scheme = Palette
    val open = game.open
    Row(
        Modifier.fillMaxWidth()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(scheme.leather, scheme.leatherDeep)))
                drawRect(scheme.gold, Offset.Zero, Size(size.width, Sizes.line.toPx()))
            }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .heightIn(min = Sizes.bottomBar)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val page = open != GameBar.Opened.Party && open != GameBar.Opened.Journal && open != GameBar.Opened.More
        Tab(Glyph.Story, "Story", page && game.map != true, game.shown, game.intents::close)
        Tab(Glyph.Party, "Party", open == GameBar.Opened.Party, game.party, game.intents::toggleParty, FrameShortcut.Party)
        Tab(Glyph.Journal, "Journal", open == GameBar.Opened.Journal, game.shown, game.intents::toggleJournal, FrameShortcut.Journal)
        game.map?.let { shown -> Tab(Glyph.Map, MAP, page && shown, enabled = true, game.intents::showMap) }
        Tab(Glyph.More, "More", open == GameBar.Opened.More, game.shown, game.intents::toggleMore)
    }
}

/**
 * One of the bottom bar's places: its [glyph] over its [label], the glyph gold under a gold rule while [selected], the
 * label always in the leather's ink. One not
 * [enabled] is faded, read out as unavailable and does nothing; one selected is not pressed again.
 */
@Composable
private fun RowScope.Tab(glyph: Glyph, label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit, command: FrameShortcut? = null) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val hovered by presses.collectIsHoveredAsState()
    val key = command?.takeIf { enabled }?.let { LocalKeyNames.current?.command(it.letter) }
    val scheme = Palette
    val alpha = if (enabled) 1f else FADED
    val glyphTint = (if (selected) scheme.gold else scheme.leatherInk).copy(alpha = alpha)
    val press = { if (enabled && !selected) onClick() }
    Column(
        Modifier.weight(1f).heightIn(min = Sizes.bottomBar)
            .focusRing(focused, RectangleShape, scheme.focusDark)
            .drawBehind { if (selected) drawRect(scheme.gold, Offset.Zero, Size(size.width, Sizes.tabRule.toPx())) }
            .hoverable(presses)
            .selectable(selected, presses, indication = null, role = Role.Tab, onClick = press)
            // Read by its label alone, as the bar's buttons are, so a place is found by the same name on every width.
            .clearAndSetSemantics {
                this[SemanticsProperties.ContentDescription] = listOfNotNull(label, key)
                role = Role.Tab
                this.selected = selected
                if (!enabled) disabled()
                onClick {
                    press()
                    true
                }
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        key?.let { KeyTip("$label ($it)", hovered || focused, above = true) }
        Icon(glyph.vector, null, Modifier.size(Sizes.icon), tint = glyphTint)
        Text(label, color = scheme.leatherInk.copy(alpha = alpha), style = MaterialTheme.typography.labelMedium)
    }
}

private const val FADED = 0.5f

/** What the phone's tab that shows a fight's board alone is called. */
internal const val MAP = "Map"
