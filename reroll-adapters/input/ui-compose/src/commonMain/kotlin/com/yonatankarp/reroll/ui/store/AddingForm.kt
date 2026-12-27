package com.yonatankarp.reroll.ui.store

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.ui.look.Heading

/**
 * The form a store is added with: what a store is, the repository's field and the token's, each with why it was
 * refused under it, the token's saying where it is kept on this [device]. A [heading] stands over it on a desktop's
 * page; a phone's top line names it instead. Return in either field adds the store.
 */
@Composable
internal fun ColumnScope.AddingForm(screen: StoreScreen.Listed, device: String, intents: StoreIntents, heading: Boolean) {
    if (heading) Heading(ADD_A_STORE)
    Text("A store is a GitHub repository that offers books and adventures to install. Its owner gives you its name.", style = MaterialTheme.typography.bodyLarge)
    StoreField(
        REPOSITORY,
        screen.repo,
        intents.writeRepo,
        intents.add,
        hint = REPOSITORY_HINT,
        refusal = screen.refusal?.takeIf { it == FieldRefusal.NotARepo },
        enabled = !screen.busy,
    )
    StoreField(
        TOKEN,
        screen.token,
        intents.writeToken,
        intents.add,
        help = keptIn(device),
        refusal = screen.refusal?.takeIf { it == FieldRefusal.NotAToken },
        secret = true,
        enabled = !screen.busy,
    )
}

/** The repository's field, and what it holds while empty. */
internal const val REPOSITORY = "Repository"
internal const val REPOSITORY_HINT = "owner/repo, or a link to it on GitHub"

/** The button that adds the store written. */
internal const val ADD_STORE = "Add store"
