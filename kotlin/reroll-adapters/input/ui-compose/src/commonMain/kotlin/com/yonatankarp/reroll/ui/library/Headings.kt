package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * The [book]'s headings under a search of them: how many hold what is searched for, then the first [SHOWN] of them in
 * the book's order, under their chapters, each with the heading above it and what was searched for underlined,
 * pressed to read it ([onRead]), the one being read banded; a row leads on to its section on a [phone].
 */
@Composable
internal fun Headings(
    screen: LibraryScreen.Listed,
    book: LibraryBook,
    phone: Boolean,
    onSearch: (String) -> Unit,
    onRead: (LibraryBook.Section) -> Unit,
    modifier: Modifier,
) {
    val found = screen.found
    val shown = found.take(SHOWN)
    Column(modifier) {
        SearchField(screen.query, onSearch, book.title)
        Text(counted(found.size), Modifier.padding(top = Sizes.near), style = MaterialTheme.typography.bodyMedium, color = Palette.muted)
        LazyColumn(Modifier.weight(1f).padding(top = Sizes.near)) {
            shown.forEachIndexed { at, section ->
                val chapter = section.path.first().takeIf { section.path.size > 1 }
                if (chapter != null && shown.getOrNull(at - 1)?.path?.first() != chapter) {
                    item { Text(chapter, Modifier.padding(top = Sizes.apart, bottom = Sizes.near / 2), style = MaterialTheme.typography.titleSmall) }
                }
                item {
                    FoldingRow(
                        marked(section.heading, screen.query), { onRead(section) },
                        words = section.path.getOrNull(section.path.size - 2)?.takeIf { section.path.size > 2 },
                        leads = phone,
                        chosen = screen.reading?.section == section,
                    )
                }
            }
            if (found.size > shown.size) item { Text("The first $SHOWN of ${found.size} headings. Search to find the rest.", Modifier.padding(top = Sizes.near), style = MaterialTheme.typography.bodyMedium) }
            if (found.isEmpty()) item { Text(NONE_FOUND, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

/** The search of a book's headings, with a button that empties it once it holds anything; Esc puts it down. */
@Composable
private fun SearchField(query: String, onSearch: (String) -> Unit, title: String) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        query,
        onSearch,
        Modifier.fillMaxWidth().semantics { contentDescription = "$SEARCH $title" }.onPreviewKeyEvent { event -> putsDown(event.key, event.type, focus) },
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = { Text(SEARCH, style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = { Icon(Glyph.Search.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink) },
        trailingIcon = if (query.isEmpty()) null else {
            { ClearButton { onSearch("") } }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Palette.panel,
            unfocusedContainerColor = Palette.panel,
            focusedBorderColor = Palette.focus,
            unfocusedBorderColor = Palette.edge,
            cursorColor = Palette.ink,
            focusedPlaceholderColor = Palette.muted,
            unfocusedPlaceholderColor = Palette.muted,
        ),
    )
}

// The search's clearing cross, a fingertip across, ringed with the keyboard's focus.
@Composable
private fun ClearButton(onClear: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    Box(
        Modifier.focusRing(focused, CircleShape, Palette.focus)
            .size(Sizes.fingertip)
            .clickable(presses, null, role = Role.Button, onClick = onClear)
            .semantics { contentDescription = CLEAR },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Glyph.Close.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink)
    }
}

// Esc in the search puts it down, so the next Esc leaves the library as it does everywhere else on the screen.
private fun putsDown(key: Key, type: KeyEventType, focus: FocusManager): Boolean {
    if (key != Key.Escape) return false
    if (type == KeyEventType.KeyDown) focus.clearFocus()
    return true
}

// The [heading] with the first place it holds what is searched for ([query]) underlined.
private fun marked(heading: String, query: String): AnnotatedString {
    val wanted = query.trim()
    val at = if (wanted.isEmpty()) -1 else heading.indexOf(wanted, ignoreCase = true)
    return buildAnnotatedString {
        append(heading)
        if (at >= 0) addStyle(SpanStyle(textDecoration = TextDecoration.Underline), at, at + wanted.length)
    }
}

private fun counted(headings: Int): String = if (headings == 1) "1 heading" else "$headings headings"

/** The most headings listed at once, which is plenty once a search narrows them. */
internal const val SHOWN = 300

/** What the search says before anything is typed, and its clearing button. */
internal const val SEARCH = "Search headings"
internal const val CLEAR = "Clear the search"

/** What the headings say when none holds what is searched for. */
internal const val NONE_FOUND = "No heading has that in it."
