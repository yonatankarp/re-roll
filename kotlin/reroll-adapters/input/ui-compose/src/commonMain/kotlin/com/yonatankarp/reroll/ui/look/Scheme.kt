package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color

/**
 * The colours of the book, by day ([Light]) or by candlelight ([Dark]): its paper and ink, the oxblood of its titles
 * and seals, the gilt and brass of its ornament, the vellum of what the player picks, the leather of its cover and bar,
 * and the table it lies on. Night changes the light alone: the leather and the materials keep their look, and the
 * paintings are never tinted. Every colour on screen is one of these, read through [Palette].
 */
class Scheme(
    /** The page. */
    val parchment: Color,

    /** The page where the light falls on it, a little above its middle. */
    val pageCentre: Color,

    /** The darkest the page falls off to toward its corners; no text is ever written on darker. */
    val pageDeep: Color,

    /** The page curving down into the spine. */
    val gutter: Color,

    /** A sheet laid on the page: a folio, a letter. */
    val panel: Color,

    /** The fresh top of a slip of vellum, fading to [panel] below: a choice, a card, a letter. */
    val vellum: Color,

    /** A slip of vellum pressed, a selected row. */
    val band: Color,

    /** Text. */
    val ink: Color,

    /** Text that matters less: a hint, a credit, a disabled control's words. */
    val muted: Color,

    /** Small capitals heading a group, and a secondary button's border. */
    val label: Color,

    /** Titles, and the words of a secondary button. */
    val accent: Color,

    /** The fill of the one button to prefer and of a seal; by day the titles' oxblood, by candlelight a brighter red. */
    val fill: Color,

    /** [fill] while it is pressed. */
    val fillPressed: Color,

    /** The edge of a [fill]: by day the fill itself, by candlelight a gilt line, since the red alone is too dark against a panel. */
    val fillEdge: Color,

    /** Text and numerals on [fill]. */
    val accentInk: Color,

    /** A secondary button pressed: the oxblood washed over the page. */
    val wash: Color,

    /** What went well: a save kept. */
    val success: Color,

    /** What cannot be taken back: the words and edge of a button that deletes. */
    val danger: Color,

    /** A button that deletes, pressed: the danger washed over the page. */
    val dangerWash: Color,

    /** The one option chosen among tiles, deep oxblood leather, where the light catches it, in its middle and in shade. */
    val selectedLight: Color,
    val selected: Color,
    val selectedDeep: Color,

    /** The edge of a chosen tile: by day the oxblood itself, by candlelight a gilt line. */
    val selectedEdge: Color,

    /** Gold foil struck into a chosen tile: its name and its check. */
    val foil: Color,

    /** The border of a control or a card a player reads. */
    val edge: Color,

    /** The cut edge of a slip of vellum: paper, not an outline. */
    val cardEdge: Color,

    /** The track of a switch that is off and the part of a slider's track not yet filled. */
    val trackOff: Color,

    /** The ring a control with the keyboard's focus wears on the page: ink by day, gilt by candlelight. */
    val focus: Color,

    /** The ring a control with the keyboard's focus wears on leather. */
    val focusDark: Color,

    /** The warm halo of a control with the keyboard's focus, beside its ring. */
    val glow: Color,

    /** Gold leaf: the rule along the bar's foot and ornament on leather. */
    val gold: Color,

    /** Ornament on the page: the divider, a medallion's rim; brass by day, gold by candlelight. */
    val brass: Color,

    /** The outer line of a brass rim. */
    val brassDeep: Color,

    /** Gilt where the light catches it, on a plate's moulding and the pages' edges. */
    val giltLight: Color,

    /** Gilt. */
    val gilt: Color,

    /** Gilt in shade. */
    val giltDeep: Color,

    /** A wax seal where the light catches it. */
    val waxLight: Color,

    /** A wax seal. */
    val wax: Color,

    /** A wax seal in shade. */
    val waxDeep: Color,

    /** The bar's leather at its top. */
    val leather: Color,

    /** The bar's leather at its foot. */
    val leatherDeep: Color,

    /** A raised disc or pill on the leather: a button on the bar. */
    val leatherRaised: Color,

    /** The ring of a button on the leather. */
    val leatherRing: Color,

    /** Text on [leather]. */
    val leatherInk: Color,

    /** Text on [leather] not yet reached, such as a step still to come. */
    val leatherMuted: Color,

    /** The stitches along the bar. */
    val stitch: Color,

    /** The book's cover at its top. */
    val cover: Color,

    /** The book's cover at its foot. */
    val coverDeep: Color,

    /** The dark of the line tooled into the cover. */
    val tooling: Color,

    /** The light lower lip of the line tooled into the cover. */
    val toolingLip: Color,

    /** The table the book lies on, at the window's edges. */
    val table: Color,

    /** The table under the light. */
    val tableLit: Color,

    /**
     * Soft shadow: what the player can pick lifts from the page on it. By day elevation 1's deepest layer; by night,
     * on dark paper, elevation 2's middle one, the only shadow that still reads there.
     */
    val shade: Color,
) {
    companion object {
        /** The book by day. */
        val Light = Scheme(
            parchment = Color(0xFFEEE5CE),
            pageCentre = Color(0xFFF6EEDB),
            pageDeep = Color(0xFFE4D4AE),
            gutter = Color(0xFFCDB98E),
            panel = Color(0xFFFBF6E9),
            vellum = Color(0xFFFDF9EE),
            band = Color(0xFFE9DBB8),
            ink = Color(0xFF221B12),
            muted = Color(0xFF5E5240),
            label = Color(0xFF6B5019),
            accent = Color(0xFF58180D),
            fill = Color(0xFF58180D),
            fillPressed = Color(0xFF4A140B),
            fillEdge = Color(0xFF58180D),
            accentInk = Color(0xFFF3DCC5),
            wash = Color(0x2458180D),
            success = Color(0xFF2F6B22),
            danger = Color(0xFF8E2A19),
            dangerWash = Color(0x248E2A19),
            selectedLight = Color(0xFF6E2414),
            selected = Color(0xFF58180D),
            selectedDeep = Color(0xFF3E0F07),
            selectedEdge = Color(0xFF58180D),
            foil = Color(0xFFE3C77A),
            edge = Color(0xFF86693A),
            cardEdge = Color(0xFFD9C59C),
            trackOff = Color(0xFF7D6E52),
            focus = Color(0xFF221B12),
            focusDark = Color(0xFFE3C77A),
            glow = Color(0x66C9AD6A),
            gold = Color(0xFFC9AD6A),
            brass = Color(0xFF9C7A2E),
            brassDeep = Color(0xFF6E5528),
            giltLight = Color(0xFFE2CB8C),
            gilt = Color(0xFFB99550),
            giltDeep = Color(0xFF7C5E28),
            waxLight = Color(0xFF74261A),
            wax = Color(0xFF58180D),
            waxDeep = Color(0xFF3A0E07),
            leather = Color(0xFF2B1D14),
            leatherDeep = Color(0xFF22170F),
            leatherRaised = Color(0xFF3A2819),
            leatherRing = Color(0xFF6B5230),
            leatherInk = Color(0xFFEEE5CE),
            leatherMuted = Color(0xFFA8957A),
            stitch = Color(0xFF9C7F55),
            cover = Color(0xFF3E2919),
            coverDeep = Color(0xFF25170D),
            tooling = Color(0xFF160D07),
            toolingLip = Color(0xFF5C432C),
            table = Color(0xFF150F0A),
            tableLit = Color(0xFF3A2818),
            shade = Color(0x404A321A),
        )

        /** The book by candlelight: the same book, a warmer and dimmer light, the materials unchanged. */
        val Dark = Scheme(
            parchment = Color(0xFF1E1711),
            pageCentre = Color(0xFF3A2A1D),
            pageDeep = Color(0xFF17110C),
            gutter = Color(0xFF110C08),
            panel = Color(0xFF2A2119),
            vellum = Color(0xFF30261D),
            band = Color(0xFF3A2C20),
            ink = Color(0xFFEDE3CC),
            muted = Color(0xFFBFAF8F),
            label = Color(0xFFD4B46A),
            accent = Color(0xFFE7B08F),
            fill = Color(0xFFB8432A),
            fillPressed = Color(0xFFA23A24),
            fillEdge = Color(0xFFE3C77A),
            accentInk = Color(0xFFF8EBD8),
            wash = Color(0x2EE7B08F),
            success = Color(0xFF6FB257),
            danger = Color(0xFFE39A80),
            dangerWash = Color(0x2EE39A80),
            selectedLight = Color(0xFF6A2A1C),
            selected = Color(0xFF5A2116),
            selectedDeep = Color(0xFF3A120A),
            selectedEdge = Color(0xFFE3C77A),
            foil = Color(0xFFE3C77A),
            edge = Color(0xFF9A7F52),
            cardEdge = Color(0xFF4A3A2A),
            trackOff = Color(0xFF8A7A5C),
            focus = Color(0xFFE3C77A),
            focusDark = Color(0xFFE3C77A),
            glow = Color(0x40E3B86A),
            gold = Color(0xFFC9AD6A),
            brass = Color(0xFFC9AD6A),
            brassDeep = Color(0xFF6E5528),
            giltLight = Color(0xFFE2CB8C),
            gilt = Color(0xFFB99550),
            giltDeep = Color(0xFF7C5E28),
            waxLight = Color(0xFFB8432A),
            wax = Color(0xFFA23A24),
            waxDeep = Color(0xFF7A2817),
            leather = Color(0xFF2B1D14),
            leatherDeep = Color(0xFF22170F),
            leatherRaised = Color(0xFF3A2819),
            leatherRing = Color(0xFF6B5230),
            leatherInk = Color(0xFFEEE5CE),
            leatherMuted = Color(0xFFA8957A),
            stitch = Color(0xFF9C7F55),
            cover = Color(0xFF3E2919),
            coverDeep = Color(0xFF25170D),
            tooling = Color(0xFF160D07),
            toolingLip = Color(0xFF5C432C),
            table = Color(0xFF0E0A07),
            tableLit = Color(0xFF2E1C0E),
            shade = Color(0x59000000),
        )
    }
}
