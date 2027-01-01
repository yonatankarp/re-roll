package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * How a fight's board is drawn: the least a square may be on a screen a finger plays on, the share of a square a token
 * fills, the lines of the grid and of a mark, how far apart a mark's hatching runs, the most a battle map zooms in from
 * its fitted size and each notch of zooming, and the colours a board's squares and tokens are marked in over the page's
 * own: the side a token fights on, its turn, and the ground under it; the fog over what the party has not seen; how a
 * token tells its health and conditions, how the fight's moments are played over the board, and the plate a foe first
 * seen is shown on.
 */
object Battle {
    /** The least a square is drawn where it is played by touch, so a finger can take it. */
    val leastSquare = Sizes.fingertip

    /** How much of its square a token fills, leaving the grid line and its neighbour's ring clear. */
    const val TOKEN_SHARE = 0.84f

    /** How wide the panel of actions beside a desktop's board is, as the mocks draw it. */
    val panel = 400.dp

    /** How much of a phone's room under the bars the sheet of actions takes while it is lowered. */
    const val SHEET_LOWERED = 0.55f

    /** How much of a phone's room under the bars the sheet of actions takes once it is pulled up. */
    const val SHEET_RAISED = 0.65f

    /** The bar drawn on the sheet's handle, a thumb's width across. */
    val handle = DpSize(40.dp, 4.dp)

    /** How much of the disc inside a token's rings, across and down, its initials are fitted to. */
    const val INITIAL_SHARE = 0.65f

    /** A token's initials' line, as tall as they are. */
    val initialLine = 1.em

    /** The least and the most a token's initials are set at, fitted between them to the token: a token its rings all but fill keeps them, a speck. */
    val leastInitial = 0.1.sp
    val mostInitial = 120.sp

    /** A token's ring, the colour of its side. */
    val tokenRing = 3.dp

    /** The ink ring around the token whose turn it is, outside its side's ring. */
    val actingRing = 3.dp

    /** A grid line. */
    val gridLine = 1.dp

    /** A line of a mark: a hatch, the edge of cover. */
    val markLine = 1.5.dp

    /** The space between the lines of a hatched square, and between the ripples of a square of shallow water. */
    val hatch = 8.dp

    /** How far a ripple on shallow water rises and falls about its line. */
    val rippleHeight = 1.5.dp

    /** The space between the dots a square in dim light is stippled with. */
    val stipple = 5.dp

    /** A stipple dot's radius. */
    val dot = 0.9.dp

    /** The tokens in the column of fighters at the board's edge. */
    val orderToken = 40.dp

    /** How faint a board's button is drawn while it does nothing, as fully zoomed in. */
    const val UNOFFERED = 0.5f

    /** The most a board zooms in from its fitted size, unless its least square needs more. */
    const val MOST_ZOOM = 4f

    /** How much one press of zoom in grows the board, and zoom out shrinks it. */
    const val ZOOM_STEP = 1.25f

    /** An ally's ring: the deep blue of the party's tokens. */
    val ally = Color(0xFF2F4A6B)

    /** The grid's lines over the page or a map. */
    fun Scheme.grid(onMap: Boolean): Color = ink.copy(alpha = if (onMap) 0.18f else 0.3f)

    /** A wall's square on a bare grid. */
    val Scheme.wall: Color get() = ink.copy(alpha = 0.55f)

    /** The hatching of a square that gives a foe an Opportunity Attack. */
    val Scheme.risky: Color get() = danger.copy(alpha = 0.6f)

    /** The dot on a square in reach that gives no foe an Opportunity Attack, where most in reach would. */
    val Scheme.safe: Color get() = ink.copy(alpha = 0.6f)

    /** How wide that dot is. */
    val safeDot = 8.dp

    /** The hatching of difficult ground. */
    val Scheme.difficult: Color get() = brassDeep.copy(alpha = 0.55f)

    /** The edge of a square of cover. */
    val Scheme.coverEdge: Color get() = brassDeep

    /** Water's wash. */
    val water: Color = ally.copy(alpha = 0.3f)

    /**
     * The ripples drawn over shallow water's wash, so it reads apart from dim light without its colour: the party's deep
     * blue on the day's parchment, lifted halfway to the page's ink on the night's, where the deep blue would sink.
     */
    val Scheme.ripple: Color get() = lerp(ally, ink, if (ink.luminance() > parchment.luminance()) HALF else 0f).copy(alpha = 0.9f)

    /** Halfway, as the night's ripple is lifted toward the ink. */
    private const val HALF = 0.5f

    /** Deep water's wash, darker than the shallows'. */
    val deepWater: Color = ally.copy(alpha = 0.55f)

    /** The shade of dim light. */
    val dim: Color = Color.Black.copy(alpha = 0.22f)

    /** The stipple over dim light's shade, in the page's ink, so it reads apart from water without its colour. */
    val Scheme.stippled: Color get() = ink.copy(alpha = 0.6f)

    /** The shade of darkness. */
    val dark: Color = Color.Black.copy(alpha = 0.5f)

    /** A door's wood, drawn as a slab across its doorway. */
    val Scheme.door: Color get() = brassDeep

    /** The dark line round a door's slab, so it reads at any zoom. */
    val Scheme.doorEdge: Color get() = ink

    /** The faint arc an open door's leaf swung through. */
    val Scheme.doorSwing: Color get() = brassDeep.copy(alpha = 0.45f)

    /** How thick a door's slab is drawn, as a share of its square. */
    const val DOOR_SHARE = 0.26f

    /**
     * The warm glow of a lit square, lamplight over the map: a soft, pale gold glaze, so the parchment, the grid and the
     * marks on the ground read through it and a lit area never sits on the map as a flat block.
     */
    val lit: Color = Color(0xFFEFC47E).copy(alpha = 0.3f)

    /**
     * The aged parchment over the square [x] across and [y] down that the party has never seen, mottled a little square
     * by square, the same every time, so it reads as old paper rather than a flat fill.
     */
    fun unseen(x: Int, y: Int): Color {
        val mottle = (x * 73 + y * 151 + x * y * 7) % 23 - 11
        return Color(226 + mottle, 208 + mottle, 170 + mottle)
    }

    /** The sepia shade over a square the party saw once but does not see now. */
    val remembered: Color = Color(58, 40, 20, 105)

    /** The wash of a square that answers what the player is asked. */
    val Scheme.spot: Color get() = brassDeep.copy(alpha = 0.22f)

    /** The edge of a square that answers what the player is asked. */
    val Scheme.spotEdge: Color get() = brassDeep.copy(alpha = 0.6f)

    /** The wash of the square pointed at, or tapped once to see where it leads. */
    val Scheme.pointed: Color get() = brassDeep.copy(alpha = 0.5f)

    /** The dashed route walked to the square pointed at. */
    val Scheme.route: Color get() = brassDeep

    /** The route to a square that gives a foe an Opportunity Attack. */
    val Scheme.riskyRoute: Color get() = danger

    /** The squares a foe's melee reaches, washed and edged. */
    val Scheme.reach: Color get() = danger.copy(alpha = 0.14f)

    /** The dashed edge of the squares a foe's melee reaches. */
    val Scheme.reachEdge: Color get() = danger.copy(alpha = 0.6f)

    /** The wash of the squares an area aimed at the square pointed at lands on. */
    val Scheme.area: Color get() = danger.copy(alpha = 0.28f)

    /** The edge of each square an area lands on. */
    val Scheme.areaEdge: Color get() = danger.copy(alpha = 0.8f)

    /** The ring round a fighter chosen as a target, outside its side's, and the mark telling how many times. */
    val Scheme.chosen: Color get() = edge

    /** The ring round a fighter chosen as a target. */
    val chosenRing = 3.dp

    /**
     * The dark ring round each dot of a shorter way's route where the scheme's red is pale, as by candlelight, so the
     * dots stand out at 3:1 from a light map; none by day, where the red itself is dark enough and a ring would hide it.
     */
    val Scheme.routeHalo: Color? get() = Color(0xFF1E1711).copy(alpha = 0.85f).takeIf { danger.luminance() > PALE }

    /** How light a red is before its dots need a dark ring to stand out from a light map. */
    private const val PALE = 0.18f

    /** The route's line. */
    val routeLine = 3.dp

    /** The dashes of the route and of a reach's edge. */
    val dash = 6.dp

    /** The dark slip a walk's cost is told on over the map, as a board's labels are. */
    val Scheme.slip: Color get() = ink.copy(alpha = 0.88f)

    /** The most lines an attack's caption wraps to before it is cut short, so a phone shows it whole. */
    const val CAPTION_LINES = 2

    /** The shield on a foe's token telling the cover it has against the player. */
    val shield: Color = ally

    /** How far a shield stands out past its token's top right. */
    val shieldOut = 8.dp

    /** A shield's shape: square shouldered, rounded to a point below. */
    val shieldShape = RoundedCornerShape(topStartPercent = 15, topEndPercent = 15, bottomStartPercent = 50, bottomEndPercent = 50)

    /** The ring outside a token telling how much of its hit points it has left, drained clockwise from the top. */
    val healthRing = 3.dp

    /** What a foe's token has left of its hit points, on the ring round it. */
    val health: Color = Color(0xFFD9533A)

    /** What the player's own token has left of its hit points: gold, which is only ever theirs. */
    val Scheme.ownHealth: Color get() = gold

    /** What a companion's token has left of its hit points: parchment, neither the player's gold nor the foes' red. */
    val Scheme.friendHealth: Color get() = parchment

    /** The ring round the one whose turn it is: ink, never the player's gold, with a hairline of parchment inside it. */
    val Scheme.turnRing: Color get() = ink

    /** The track a token's health drains along, dark under the map's light. */
    val healthTrack: Color = Color(0xFF1A110B)

    /** How faint a fighter that is down is drawn. */
    const val DOWN_ALPHA = 0.6f

    /** A condition's badge over a token. */
    val badge = 16.dp

    /** How tall a badge's letters are, as a share of the badge. */
    const val BADGE_LETTER_SHARE = 0.5f

    /** How tall the figures of a token's number are, as a share of its badge: two of them fit across it. */
    const val NUMBER_SHARE = 0.65f

    /** A condition's badge, dark oxblood, its letters and edge parchment. */
    val badgeFill: Color = Color(0xFF3A120C)

    /** The die another fighter throws, landing between it and the one it is thrown at. */
    val cueDie = 40.dp

    /** A heal's points rising over its token, green on the dark slip. */
    val healed: Color = Color(0xFF7FD08A)

    /** The glow round a fighter casting a spell. */
    val castGlow: Color = Color(0xFFB38CFF)

    /** The glow round a legendary creature taking a legendary action, and the words over it. */
    val legendaryGlow: Color = Color(0xFFFFD36B)

    /** An arrow flying to the one it is shot at, as the old board drew it: its wooden shaft and its steel head. */
    val arrowShaft: Color = Color(0xFF6B4A2B)
    val arrowHead: Color = Color(0xFFD8D8D8)

    /** An arrow's length and its shaft's thickness. */
    val arrowLength = 34.dp
    val arrowShaftWidth = 3.dp

    /** A spell's bolt streaking to the one it is cast at: white at its heart, violet round it, and the glow it gives. */
    val boltHeart: Color = Color.White
    val boltRim: Color = Color(0xFFC9A6FF)
    val boltFade: Color = Color(0x008C5AFF)
    val boltGlow: Color = Color(0xFFAA78FF)

    /** A bolt's width, and how far its glow reaches beyond it: the old shadow's 8px spread and 18px blur. */
    val bolt = 22.dp
    val boltGlowReach = 26.dp

    /** The lair's red shadow closing in round the board. */
    val lairShadow: Color = Color(0xFF962814).copy(alpha = 0.7f)

    /** How wide a glow round a token is, as a share of a square. */
    const val GLOW_SHARE = 1.6f

    /** How high a word or a number rises over a token as it plays, as a share of a square. */
    const val CUE_RISE = 0.5f

    /** The dot of each thing the player's turn may be spent on, filled while it is not. */
    val turnMark = 10.dp

    /** A swatch in the board's legend, a mark drawn as on a square. */
    val swatch = 16.dp

    /** How thick the bar of the movement a turn has left is drawn. */
    val movementBar = 6.dp

    /** How far apart the stripes of the movement a walk would spend are drawn on the bar of the movement left. */
    val movementHatch = 4.dp

    /** The track the movement a turn has left runs along. */
    val Scheme.movementTrack: Color get() = ink.copy(alpha = 0.15f)

    /** How large the picture of a foe first seen is drawn on its plate. */
    val sightPicture = 200.dp

    /** The widest a plate of a foe first seen is drawn. */
    val sightWidth = 520.dp
}
