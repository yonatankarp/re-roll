package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.frame.TopBar
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Faces
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Scheme
import com.yonatankarp.reroll.ui.look.Subheading
import com.yonatankarp.reroll.ui.look.paper

/** One sheet of the look: every colour of the palette, every typeface and every style of type, and the buttons. */
@Composable
fun aTypeSheet() {
    BookTheme {
        Column(Modifier.fillMaxSize().paper()) {
            TopBar(TextSize.Regular, onTextSize = {}, WidthClass.Desktop, onSound = {}, onAbout = {}, onSettings = {})
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Subheading("Colours")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    coloursOf(Palette).forEach { (name, colour) -> Swatch(name, colour) }
                }
                Subheading("Typefaces")
                val faces = Faces.read()
                Face("Bookinsanity, for what is read", TextStyle(fontFamily = faces.body))
                Face("Bookinsanity bold", TextStyle(fontFamily = faces.body, fontWeight = FontWeight.Bold))
                Face("Bookinsanity italic", TextStyle(fontFamily = faces.body, fontStyle = FontStyle.Italic))
                Face("Bookinsanity bold italic", TextStyle(fontFamily = faces.body, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                Face("Mr Eaves Small Caps, for headings", TextStyle(fontFamily = faces.heading))
                Face("Nodesto Caps Condensed, for the game's name", TextStyle(fontFamily = faces.title))
                Face("Scaly Sans, for buttons and labels", TextStyle(fontFamily = faces.face))
                Face("Scaly Sans bold", TextStyle(fontFamily = faces.face, fontWeight = FontWeight.Bold))
                Face("Scaly Sans Caps, for small labels", TextStyle(fontFamily = faces.caps))
                Face("Scaly Sans Caps bold", TextStyle(fontFamily = faces.caps, fontWeight = FontWeight.Bold))
                Subheading("Styles")
                Box(Modifier.background(Palette.leather).padding(8.dp)) { Text("The game's name, on the bar", style = MaterialTheme.typography.titleLarge) }
                Heading("A page's heading")
                Subheading("A section's heading, over a gold rule")
                Text("What is read: Two dead horses block the trail, and the crows have been at them.", style = MaterialTheme.typography.bodyLarge)
                Text("A hint or a credit, quieter.", style = MaterialTheme.typography.bodyMedium)
                Text("A small label in capitals", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BookButton(PREFERRED, {}, look = ButtonLook.Filled)
                    BookButton("Any other button", {})
                    BookButton("Not now", {}, enabled = false)
                    Box(Modifier.background(Palette.leather).padding(8.dp)) { BookButton("On the bar", {}, look = ButtonLook.Leather) }
                }
            }
        }
    }
}

/** The sheet's button to prefer, by what it says. */
const val PREFERRED = "The button to prefer"

@Composable
private fun Swatch(name: String, colour: Color) {
    Column(Modifier.width(140.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().size(width = 140.dp, height = 48.dp).background(colour).border(BorderStroke(1.dp, Palette.edge)))
        Text(name, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Face(name: String, style: TextStyle) {
    Text("$name: Re-roll the dice, 1 2 3 4 5 6", style = style.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize, color = Palette.ink))
}

private fun coloursOf(scheme: Scheme) = listOf(
    "parchment" to scheme.parchment,
    "page centre" to scheme.pageCentre,
    "page deep" to scheme.pageDeep,
    "gutter" to scheme.gutter,
    "panel" to scheme.panel,
    "vellum" to scheme.vellum,
    "band" to scheme.band,
    "ink" to scheme.ink,
    "muted" to scheme.muted,
    "label" to scheme.label,
    "accent" to scheme.accent,
    "fill" to scheme.fill,
    "fill pressed" to scheme.fillPressed,
    "fill edge" to scheme.fillEdge,
    "accent ink" to scheme.accentInk,
    "wash" to scheme.wash,
    "success" to scheme.success,
    "edge" to scheme.edge,
    "card edge" to scheme.cardEdge,
    "focus" to scheme.focus,
    "focus dark" to scheme.focusDark,
    "glow" to scheme.glow,
    "gold" to scheme.gold,
    "brass" to scheme.brass,
    "brass deep" to scheme.brassDeep,
    "gilt light" to scheme.giltLight,
    "gilt" to scheme.gilt,
    "gilt deep" to scheme.giltDeep,
    "wax light" to scheme.waxLight,
    "wax" to scheme.wax,
    "wax deep" to scheme.waxDeep,
    "leather" to scheme.leather,
    "leather deep" to scheme.leatherDeep,
    "leather raised" to scheme.leatherRaised,
    "leather ring" to scheme.leatherRing,
    "leather pressed" to scheme.leatherPressed,
    "leather ink" to scheme.leatherInk,
    "stitch" to scheme.stitch,
    "cover" to scheme.cover,
    "cover deep" to scheme.coverDeep,
    "tooling" to scheme.tooling,
    "tooling lip" to scheme.toolingLip,
    "table" to scheme.table,
    "table lit" to scheme.tableLit,
    "shade" to scheme.shade,
)
