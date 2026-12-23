package com.yonatankarp.reroll.ui.store

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.ui.frame.movedByArrows
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Seal
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The player's stores, a row each, numbered in order, the one [opened] on a desktop chosen; where there are none,
 * words saying what a store is; then the row that opens the form to add one ([onAdd]), chosen while it is open
 * ([adding]). Pressing a row opens its store ([onOpen]); on a desktop ([choosing]) moving the keyboard's focus to it
 * does too.
 */
@Composable
internal fun StoreRows(
    stores: List<ListedStore>,
    opened: StoreRepo?,
    adding: Boolean,
    choosing: Boolean,
    onOpen: (StoreRepo) -> Unit,
    onAdd: () -> Unit,
    rows: MutableMap<StoreRepo, FocusRequester>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        if (stores.isEmpty()) Text(NO_STORES, style = MaterialTheme.typography.bodyLarge)
        Column(Modifier.selectableGroup().movedByArrows(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            stores.forEachIndexed { place, store ->
                val chosen = choosing && store.repo == opened
                val focus = rows.getOrPut(store.repo) { FocusRequester() }
                StoreRow(store, place + 1, chosen, onOpen, Modifier.focusRequester(focus).onFocusChanged { if (choosing && it.isFocused && !chosen) onOpen(store.repo) })
            }
        }
        AddRow(adding && choosing, onAdd)
    }
}

/**
 * A store's row: the seal of its [number], its name, and what it offers, then its token kept behind a lock, or that it
 * couldn't be read; deep oxblood where [chosen].
 */
@Composable
private fun StoreRow(store: ListedStore, number: Int, chosen: Boolean, onOpen: (StoreRepo) -> Unit, modifier: Modifier) {
    BookCard({ onOpen(store.repo) }, modifier.fillMaxWidth(), chosen = chosen) {
        Row(
            Modifier.heightIn(min = Sizes.choice).padding(start = Sizes.apart, top = Sizes.near, end = Sizes.wide + Sizes.apart, bottom = Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.margin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Seal(number, if (chosen) Modifier.border(Sizes.rule, Palette.parchment, CircleShape).padding(Sizes.rule) else Modifier)
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                Text(store.repo.value, style = MaterialTheme.typography.titleMedium, color = if (chosen) Palette.foil else Color.Unspecified)
                Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2), verticalAlignment = Alignment.CenterVertically) {
                    val ink = if (chosen) Palette.accentInk else Palette.muted
                    if (store.offer is StoreOffer.Unread) Icon(Glyph.Info.vector, null, Modifier.size(Sizes.keyGlyph), tint = ink)
                    Text(store.offered(), style = MaterialTheme.typography.bodyMedium, color = ink)
                    store.kept()?.let { kept ->
                        Text("·", style = MaterialTheme.typography.bodyMedium, color = ink)
                        Icon(Glyph.Lock.vector, null, Modifier.size(Sizes.keyGlyph), tint = ink)
                        Text(kept, style = MaterialTheme.typography.bodyMedium, color = ink)
                    }
                }
            }
        }
    }
}

/** The row that opens the form to add a store, between hairlines: a plus, its words and an arrow on. */
@Composable
private fun AddRow(open: Boolean, onAdd: () -> Unit) {
    Column(Modifier.padding(top = Sizes.near)) {
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        Row(
            Modifier.fillMaxWidth().heightIn(min = Sizes.choice).clickable(role = Role.Button, onClick = onAdd)
                .then(if (open) Modifier.border(Sizes.line, Palette.edge) else Modifier).padding(horizontal = Sizes.apart),
            horizontalArrangement = Arrangement.spacedBy(Sizes.margin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Glyph.Plus.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink)
            Text(ADD_A_STORE, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.weight(1f))
            Icon(Glyph.Onward.vector, null, Modifier.size(Sizes.icon), tint = Palette.label)
        }
        HorizontalDivider(thickness = Sizes.rule, color = Palette.edge)
    }
}

/** The words of the row that opens the form, and of the form's heading. */
internal const val ADD_A_STORE = "Add a store"

/** What the list says where the player has added no store. */
internal const val NO_STORES = "No stores yet. A store is a GitHub repository that offers books and adventures to install."
