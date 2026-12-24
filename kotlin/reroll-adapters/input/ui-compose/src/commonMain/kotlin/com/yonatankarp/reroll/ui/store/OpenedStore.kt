package com.yonatankarp.reroll.ui.store

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageStatus
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * A store's page: its name, how its token is kept, said of this [device] ("computer" or "device"), then what it offers,
 * a package a row with Install, Update or Installed beside it; or, where it couldn't be read, why, in a tinted panel,
 * with a field for a new token and Use this token, across the page on a [phone]. A store with a token offers to forget
 * it.
 */
@Composable
internal fun ColumnScope.OpenedStore(
    screen: StoreScreen.Listed,
    store: ListedStore,
    device: String,
    intents: StoreIntents,
    phone: Boolean = false,
) {
    Heading(store.repo.value)
    tokenWords(store.token, device)?.let { words ->
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            Icon(Glyph.Lock.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink)
            Text(words, style = MaterialTheme.typography.bodyMedium, color = Palette.muted)
        }
    }
    when (val offer = store.offer) {
        is StoreOffer.Read -> Packages(screen, store, offer.packages, intents, phone)
        is StoreOffer.Unread -> {
            Unread(Notice(if (offer.tokenRefused) TOKEN_REFUSED else CANT_READ_STORE, listOf(offer.said)))
            StoreField(
                if (store.token == TokenKept.None) TOKEN else NEW_TOKEN,
                screen.token,
                intents.writeToken,
                { intents.useToken(store.repo) },
                hint = TOKEN_HINT,
                help = keptIn(device),
                refusal = screen.refusal,
                secret = true,
                enabled = !screen.busy,
            )
            Row(Modifier.fillMaxWidth()) {
                if (!phone) Spacer(Modifier.weight(1f))
                BookButton(
                    USE_TOKEN, { intents.useToken(store.repo) }, if (phone) Modifier.weight(1f) else Modifier,
                    look = ButtonLook.Primary, enabled = !screen.busy && screen.token.isNotBlank(),
                )
            }
        }
    }
}

/** Why a store couldn't be read, on a band's tint behind an ink edge, an info glyph in ink before it: a refusal, not danger. */
@Composable
private fun Unread(notice: Notice) {
    val edge = Palette.ink
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Sizes.near / 2)).background(Palette.band)
            .drawBehind { drawRect(edge, size = Size(Sizes.near.toPx() / 2, size.height)) }
            .padding(start = Sizes.margin + Sizes.near / 2, top = Sizes.margin, end = Sizes.margin, bottom = Sizes.margin),
        horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
    ) {
        Icon(Glyph.Info.vector, null, Modifier.size(Sizes.icon), tint = edge)
        NoticeLine(notice)
    }
}

/**
 * What the store offers, each package's title over what it brings and its size, between hairlines, with what installs
 * it beside it, or under the title at full width on a [phone]: Install, Update, or Installed, which presses nothing;
 * Installing while it goes in, and none pressable while a change is made.
 */
@Composable
private fun Packages(screen: StoreScreen.Listed, store: ListedStore, packages: List<OfferedPackage>, intents: StoreIntents, phone: Boolean) {
    Subheading(PACKAGES, Modifier.padding(top = Sizes.near))
    if (packages.isEmpty()) Text("This store offers nothing yet.", style = MaterialTheme.typography.bodyLarge)
    packages.forEach { offered ->
        val title = @Composable { modifier: Modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                Text(offered.title, style = MaterialTheme.typography.bodyLarge)
                Text(offered.words(), style = MaterialTheme.typography.bodyMedium, color = Palette.muted)
            }
        }
        val button = @Composable { modifier: Modifier ->
            PackageButton(offered, installing = screen.installing == offered.id, busy = screen.busy, modifier) { intents.install(store.repo, offered.id) }
        }
        if (phone) {
            Column(Modifier.fillMaxWidth().padding(vertical = Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
                title(Modifier)
                button(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(vertical = Sizes.near),
                horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                title(Modifier.weight(1f))
                button(Modifier)
            }
        }
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
    }
}

@Composable
private fun PackageButton(offered: OfferedPackage, installing: Boolean, busy: Boolean, modifier: Modifier, install: () -> Unit) {
    when {
        installing -> BookButton(INSTALLING, {}, modifier, enabled = false, description = "Installing ${offered.title}")
        else -> when (offered.status) {
            PackageStatus.Install -> BookButton(INSTALL, install, modifier, look = ButtonLook.Primary, enabled = !busy, description = "Install ${offered.title}")
            PackageStatus.Update -> BookButton(UPDATE, install, modifier, look = ButtonLook.Primary, enabled = !busy, description = "Update ${offered.title}")
            PackageStatus.Installed -> Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                Icon(Glyph.Check.vector, null, Modifier.size(Sizes.icon), tint = Palette.edge)
                Text(INSTALLED, style = MaterialTheme.typography.bodyMedium, color = Palette.muted)
            }
        }
    }
}

/**
 * Forget its token, where the store has one, then Remove store, which asks first: on a row, Remove at its end, or on a
 * [phone] one over the other at the page's start.
 */
@Composable
internal fun StoreFoot(store: ListedStore, busy: Boolean, intents: StoreIntents, modifier: Modifier = Modifier, phone: Boolean = false) {
    val forget = @Composable {
        if (store.token != TokenKept.None) {
            BookButton(FORGET_TOKEN, { intents.forgetToken(store.repo) }, look = ButtonLook.Quiet, enabled = !busy, description = "Forget the token of ${store.repo}")
        }
    }
    val remove = @Composable {
        BookButton(
            REMOVE_STORE, { intents.askToRemove(store.repo) },
            look = ButtonLook.Quiet, enabled = !busy, glyph = Glyph.Trash, description = "Remove ${store.repo}", destructive = true,
        )
    }
    if (phone) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.apart), horizontalAlignment = Alignment.Start) {
            forget()
            remove()
        }
    } else {
        Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Sizes.apart)) {
            forget()
            Spacer(Modifier.weight(1f))
            remove()
        }
    }
}

private fun tokenWords(token: TokenKept, device: String): String? = when (token) {
    TokenKept.None -> null
    TokenKept.InKeychain -> "Private. Its token is kept in this $device's keychain."
    TokenKept.UntilClosed -> "Private. Its token is kept only until the game closes: this $device has no keychain the game can use."
}

/**
 * Where a token written is kept, under its field: in the keychain where this [device] has one the game can use, which
 * is known only once it is kept (C6a).
 */
internal fun keptIn(device: String): String =
    "Kept in this $device's keychain if it has one the game can use, or else until the game closes; never in a save."

/** The field a token is written in, its label for a store with none and for one with a token, and what it holds while empty. */
internal const val TOKEN = "Token, for a private store"
internal const val NEW_TOKEN = "New token"
internal const val TOKEN_HINT = "Paste the token its owner gave you"

/** What a store that couldn't be read is told as: its token refused, or any other reason. */
internal const val TOKEN_REFUSED = "GitHub refused this store's token. Add a new one, or forget it."
internal const val CANT_READ_STORE = "This store couldn't be read. Check the repository's name, and add a token if it's private."

/** The buttons of a store's page. */
internal const val USE_TOKEN = "Use this token"
internal const val FORGET_TOKEN = "Forget its token"
internal const val REMOVE_STORE = "Remove store"

/** What a package's row offers: to install it, to update it, that it is installed, and that it is going in now. */
internal const val INSTALL = "Install"
internal const val UPDATE = "Update"
internal const val INSTALLED = "Installed"
internal const val INSTALLING = "Installing…"

private const val PACKAGES = "Packages"
