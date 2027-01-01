# `ui.look`

The classes of `com.yonatankarp.reroll.ui.look`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Battle` {
        <<object>>
        +BADGE_LETTER_SHARE: Float
        +CAPTION_LINES: Int
        +CUE_RISE: Float
        +DOOR_SHARE: Float
        +DOWN_ALPHA: Float
        +GLOW_SHARE: Float
        +INITIAL_SHARE: Float
        +MOST_ZOOM: Float
        +NUMBER_SHARE: Float
        +SHEET_LOWERED: Float
        +SHEET_RAISED: Float
        +TOKEN_SHARE: Float
        +UNOFFERED: Float
        +ZOOM_STEP: Float
        +actingRing: Dp
        +ally: Color
        +area: Color
        +areaEdge: Color
        +arrowHead: Color
        +arrowLength: Dp
        +arrowShaft: Color
        +arrowShaftWidth: Dp
        +badge: Dp
        +badgeFill: Color
        +bolt: Dp
        +boltFade: Color
        +boltGlow: Color
        +boltGlowReach: Dp
        +boltHeart: Color
        +boltRim: Color
        +castGlow: Color
        +chosen: Color
        +chosenRing: Dp
        +coverEdge: Color
        +cueDie: Dp
        +dark: Color
        +dash: Dp
        +deepWater: Color
        +difficult: Color
        +dim: Color
        +door: Color
        +doorEdge: Color
        +doorSwing: Color
        +dot: Dp
        +friendHealth: Color
        +grid(onMap: Boolean) Color
        +gridLine: Dp
        +handle: DpSize
        +hatch: Dp
        +healed: Color
        +health: Color
        +healthRing: Dp
        +healthTrack: Color
        +initialLine: TextUnit
        +lairShadow: Color
        +leastInitial: TextUnit
        +leastSquare: Dp
        +legendaryGlow: Color
        +lit: Color
        +markLine: Dp
        +mostInitial: TextUnit
        +movementBar: Dp
        +movementHatch: Dp
        +movementTrack: Color
        +orderToken: Dp
        +ownHealth: Color
        +panel: Dp
        +pointed: Color
        +reach: Color
        +reachEdge: Color
        +remembered: Color
        +ripple: Color
        +rippleHeight: Dp
        +risky: Color
        +riskyRoute: Color
        +route: Color
        +routeHalo: Color?
        +routeLine: Dp
        +safe: Color
        +safeDot: Dp
        +shield: Color
        +shieldOut: Dp
        +shieldShape: RoundedCornerShape
        +sightPicture: Dp
        +sightWidth: Dp
        +slip: Color
        +spot: Color
        +spotEdge: Color
        +stipple: Dp
        +stippled: Color
        +swatch: Dp
        +tokenRing: Dp
        +turnMark: Dp
        +turnRing: Color
        +unseen(x: Int, y: Int) Color
        +wall: Color
        +water: Color
    }
    class `ButtonLook` {
        <<enum>>
        Primary
        Quiet
        +border(scheme: Scheme) Color
        +border: Color
        +borderWidth: Dp
        +inset: Dp
        +least: Dp
        +pressed(scheme: Scheme) Color
        +pressed: Color
        +rest(scheme: Scheme) Color
        +rest: Color
        +ring(scheme: Scheme) Color
        +ring: Color
        +text(scheme: Scheme) Color
        +text(scheme: Scheme, destructive: Boolean) Color
        +text: Color
    }
    class `Dice` {
        <<object>>
        +EDGE_SHARE: Float
        +NUMBER_FALL: Float
        +NUMBER_FROM: Float
        +NUMBER_SHARE: Float
        +SET_ASIDE_ALPHA: Float
        +flight: Dp
        +gained: Dice.Pill
        +glowWidth: Dp
        +harm: Dice.Pill
        +highest: Dice.Body
        +lost: Dice.Pill
        +lowest: Dice.Body
        +perfect: Dice.Pill
        +pillWidth: Dp
        +plain: Dice.Body
        +ringWidth: Dp
        +setAside: Dp
        +thrown: Dp
        +told: Dice.Pill
    }
    class `Dice.Body` {
        <<data>>
        +edge: Color
        +light: Color
        +numbers: Color
        +shade: Color
    }
    class `Dice.Halo` {
        <<data>>
        +glow: Color
        +ring: Color
    }
    class `Dice.Pill` {
        <<data>>
        +halo: Dice.Halo?
        +mark: Color
        +rim: Color
        +words: Color
    }
    class `Faces` {
        +body: FontFamily
        +caps: FontFamily
        +face: FontFamily
        +heading: FontFamily
        +read()$ Faces
        +title: FontFamily
    }
    class `FrameShortcut` {
        <<enum>>
        Save
        Saves
        Undo
        Journal
        Party
        Larger
        Smaller
        +key: Key
        +letter: String
    }
    class `Glyph` {
        <<enum>>
        Check
        Lock
        Info
        Print
        Document
        Trash
        Dying
        Back
        Minus
        Equals
        Plus
        Star
        Onward
        Unfold
        ArrowLeft
        ArrowRight
        ArrowUp
        ArrowDown
        Return
        Rest
        Party
        Silhouette
        Journal
        Save
        Menu
        Undo
        Story
        Map
        Close
        Search
        Page
        Quiet
        Loud
        Ambience
        Music
        Effects
        Narration
        More
        Hit
        Miss
        Spell
        D20
        ShortRest
        LongRest
        Weapon
        Armor
        Potion
        Gear
        Figures
        Quill
        Anvil
        SwordAndShield
        Bullseye
        Wand
        Mask
        HeartInHand
        Axe
        Lute
        Sun
        Sprout
        CrossedSwords
        Lotus
        Helm
        Bow
        Dagger
        Spiral
        Eye
        PointedHat
        Wing
        DragonHead
        Beard
        Leaf
        Mushroom
        StandingStone
        Clover
        Laurel
        Tusks
        Horns
        Fleuron
        +vector: ImageVector
    }
    class `Key` {
        <<sealed interface>>
    }
    class `Key.Drawn` {
        <<data>>
        +glyph: Glyph
        +said: String
    }
    class `Key.Typed` {
        <<data>>
        +digit: String
    }
    class `KeyNames` {
        +command(letter: String) String?
        +escape: String
        +spoken: Boolean
    }
    class `Printed` {
        +ABILITY_COLUMN: Dp$
        +BOX_RULE: Dp$
        +CORNER: Dp$
        +DOT: Dp$
        +FIGURE: Dp$
        +GUTTER: Dp$
        +HAIRLINE: Dp$
        +INK: Color$
        +MARGIN: Dp$
        +NEAR: Dp$
        +PAGE_HEIGHT: Dp$
        +PAGE_WIDTH: Dp$
        +PAPER: Color$
        +figure: TextStyle
        +heading: TextStyle
        +label: TextStyle
        +name: TextStyle
        +number: TextStyle
        +small: TextStyle
        +subtitle: TextStyle
        +tags: TextStyle
        +text: TextStyle
    }
    class `Ruled` {
        <<object>>
        ~ruleIn(top: Int, spacing: Int) Int
        +rulePx() Int
    }
    class `Scheme` {
        +Dark: Scheme$
        +Light: Scheme$
        +band: Color
        +brass: Color
        +brassDeep: Color
        +cardEdge: Color
        +cover: Color
        +coverDeep: Color
        +danger: Color
        +dangerWash: Color
        +edge: Color
        +focus: Color
        +focusDark: Color
        +foil: Color
        +gilt: Color
        +giltDeep: Color
        +giltLight: Color
        +glow: Color
        +gold: Color
        +gutter: Color
        +ink: Color
        +inkPressed: Color
        +leather: Color
        +leatherDeep: Color
        +leatherInk: Color
        +leatherMuted: Color
        +leatherRaised: Color
        +leatherRing: Color
        +muted: Color
        +pageCentre: Color
        +pageDeep: Color
        +panel: Color
        +parchment: Color
        +scrim: Color
        +shade: Color
        +stitch: Color
        +table: Color
        +tableLit: Color
        +tooling: Color
        +toolingLip: Color
        +trackOff: Color
        +vellum: Color
        +wash: Color
    }
    class `Sizes` {
        <<object>>
        +apart: Dp
        +banner: Dp
        +bar: Dp
        +bookFoot: Dp
        +bookSide: Dp
        +bookTop: Dp
        +bottomBar: Dp
        +button: Dp
        +capGap: Dp
        +cardLift: Dp
        +choice: Dp
        +coin: Dp
        +compactSeatBar: Dp
        +control: Dp
        +cover: Dp
        +drawer: Dp
        +fanfareRule: Dp
        +fingertip: Dp
        +fleuronHeight: Dp
        +fleuronWidth: Dp
        +float: Dp
        +foldedMedallion: Dp
        +giltEdge: Dp
        +gutterFold: Dp
        +gutterShade: Dp
        +heroMedallion: Dp
        +icon: Dp
        +keyGlyph: Dp
        +keycap: Dp
        +leastBanner: Dp
        +letter: Dp
        +letterPad: Dp
        +lift: Dp
        +line: Dp
        +margin: Dp
        +medallion: Dp
        +moulding: Dp
        +near: Dp
        +number: Dp
        +ownMedallion: Dp
        +pagePad: Dp
        +pageStack: Dp
        +phoneBar: Dp
        +phoneMargin: Dp
        +readingRoom: Dp
        ~rhythm: List#lt;Dp#gt;
        +ring: Dp
        +ringGap: Dp
        +rise: Dp
        +rule: Dp
        +seal: Dp
        +sealOut: Dp
        +seatBar: Dp
        +seatBarHeight: Dp
        +sheetFoot: Dp
        +smallMedallion: Dp
        ~spaces: List#lt;Dp#gt;
        +stepperNumber: Dp
        +stepperValue: Dp
        +stitch: Dp
        +stitchGap: Dp
        +tabRule: Dp
        +tableColumn: Dp
        +thumbWidth: Dp
        +tie: Dp
        +tile: Dp
        +tilePicture: Dp
        +tileSeal: Dp
        +tooling: Dp
        +wide: Dp
    }
    class `StillMotion` {
        <<object>>
        +defaultEffectsSpec() FiniteAnimationSpec#lt;T#gt;
        +defaultSpatialSpec() FiniteAnimationSpec#lt;T#gt;
        +fastEffectsSpec() FiniteAnimationSpec#lt;T#gt;
        +fastSpatialSpec() FiniteAnimationSpec#lt;T#gt;
        +slowEffectsSpec() FiniteAnimationSpec#lt;T#gt;
        +slowSpatialSpec() FiniteAnimationSpec#lt;T#gt;
    }
    class `TypeScale` {
        <<object>>
        +LABEL: TextUnit
        +PHONE_SCREEN: TextUnit
        +READ: TextUnit
        +SCREEN: TextUnit
        +SECTION: TextUnit
        +all: List#lt;TextUnit#gt;
    }
    class `WholeWords` {
        <<data>>
        +getFontSize(constraints: Constraints, text: AnnotatedString) TextUnit
    }
    `Key` <|.. `Key.Drawn`
    `Key` <|.. `Key.Typed`
    `Dice.Pill` --> `Dice.Halo` : halo
    `Key.Drawn` --> `Glyph` : glyph
```
