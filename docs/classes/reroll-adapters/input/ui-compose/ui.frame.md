# `ui.frame`

The classes of `com.yonatankarp.reroll.ui.frame`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `BarIntents` {
        <<interface>>
        +camp()* Unit
        +close()* Unit
        +restart()* Unit
        +save()* Unit
        +showMap()* Unit
        +toggleJournal()* Unit
        +toggleMenu()* Unit
        +toggleMore()* Unit
        +toggleParty()* Unit
        +undo()* Unit
    }
    class `GameBar` {
        <<data>>
        +back() Unit
        +credits: List#lt;String#gt;
        +fallen: Boolean
        +intents: BarIntents
        +lookBack: Function0#lt;Unit#gt;?
        +making: Boolean
        +map: Boolean?
        +onLeave: Function0#lt;Unit#gt;
        +onSaves: Function0#lt;Unit#gt;
        +onStep: Function1#lt;Option.Id, Unit#gt;
        +open: GameBar.Opened?
        +party: Boolean
        +player: Sheet?
        +portrait: ImageBitmap?
        +rests: Boolean
        +shown: Boolean
        +steps: List#lt;Creation.Step#gt;
        +underWay: Boolean
        +undoForbidden: Boolean
        +undoable: Boolean
    }
    class `GameBar.Opened` {
        <<enum>>
        Camp
        Party
        Journal
        Menu
        More
    }
    class `MenuTab` {
        <<enum>>
        Sound
        Table
        About
        +label: String
    }
    class `Notice` {
        <<data>>
        +details: List#lt;String#gt;
        +invoke(words: String, details: List#lt;String#gt;)$ Notice
        +words: String
    }
    class `NumberKeys` {
        +picked(event: KeyEvent) Int?
    }
    class `PictureCache` {
        +bitmap(path: PicturePath) ImageBitmap?
    }
    class `Route` {
        <<sealed interface>>
    }
    class `Route.Library` {
        <<data object>>
    }
    class `Route.Load` {
        <<data>>
        +adventure: String
        +blurb: String?
        +card: AdventureCard
        +cover: String?
        +levels: String?
        +name: SaveName
        +of(card: AdventureCard, name: SaveName)$ Route.Load
        +save: String
        +title: String
        ~write$Self(self: Route.Load, output: CompositeEncoder, serialDesc: SerialDescriptor) Unit
    }
    class `Route.Load.$serializer` {
        <<object>>
        +childSerializers() Array#lt;KSerializer#lt;*#gt;#gt;
        +descriptor: SerialDescriptor
        +deserialize(decoder: Decoder) Route.Load
        +serialize(encoder: Encoder, value: Route.Load) Unit
    }
    class `Route.Play` {
        <<data>>
        +adventure: String
        +blurb: String?
        +card: AdventureCard
        +chosen: Map#lt;SystemSetting.Id, Option.Id#gt;
        +cover: String?
        +levels: String?
        +of(setup: Route.Setup, chosen: Map#lt;SystemSetting.Id, Option.Id#gt;)$ Route.Play
        +options: List#lt;String#gt;
        +settings: List#lt;String#gt;
        +title: String
        ~write$Self(self: Route.Play, output: CompositeEncoder, serialDesc: SerialDescriptor) Unit
    }
    class `Route.Play.$serializer` {
        <<object>>
        +childSerializers() Array#lt;KSerializer#lt;*#gt;#gt;
        +descriptor: SerialDescriptor
        +deserialize(decoder: Decoder) Route.Play
        +serialize(encoder: Encoder, value: Route.Play) Unit
    }
    class `Route.Saves` {
        <<data object>>
    }
    class `Route.Setup` {
        <<data>>
        +adventure: String
        +blurb: String?
        +card: AdventureCard
        +cover: String?
        +levels: String?
        +of(card: AdventureCard)$ Route.Setup
        +title: String
        ~write$Self(self: Route.Setup, output: CompositeEncoder, serialDesc: SerialDescriptor) Unit
    }
    class `Route.Setup.$serializer` {
        <<object>>
        +childSerializers() Array#lt;KSerializer#lt;*#gt;#gt;
        +descriptor: SerialDescriptor
        +deserialize(decoder: Decoder) Route.Setup
        +serialize(encoder: Encoder, value: Route.Setup) Unit
    }
    class `Route.Shelf` {
        <<data object>>
    }
    class `Route.Store` {
        <<data object>>
    }
    class `TextSize` {
        <<enum>>
        Regular
        Large
        Larger
        Huge
        Largest
        +larger: TextSize?
        +percent: Int
        +smaller: TextSize?
    }
    class `WidthClass` {
        <<enum>>
        Phone
        Tablet
        Desktop
        +current()$ WidthClass
        +of(window: WindowSizeClass)$ WidthClass
    }
    class `WordPlace` {
        <<enum>>
        Beside
        Under
        None
    }
    `Route` <|.. `Route.Library`
    `Route` <|.. `Route.Load`
    `Route` <|.. `Route.Play`
    `Route` <|.. `Route.Saves`
    `Route` <|.. `Route.Setup`
    `Route` <|.. `Route.Shelf`
    `Route` <|.. `Route.Store`
    `GameBar` *-- `GameBar.Opened` : open
    `GameBar` --> `BarIntents` : intents
```
