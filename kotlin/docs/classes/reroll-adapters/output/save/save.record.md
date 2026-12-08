# `save.record`

The classes of `com.yonatankarp.reroll.save.record`, in `reroll-adapters/output/save`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Fields` {
        +list(key: String, item: Fields.Item#lt;T#gt;) List#lt;T#gt;
        +listOrNull(key: String, item: Fields.Item#lt;T#gt;) List#lt;T#gt;?
        +longWhole(key: String) Long
        +longWholeOrNull(key: String) Long?
        +map(key: String, name: Function1#lt;String, K?#gt;, item: Fields.Item#lt;T#gt;) Map#lt;K, T#gt;
        +mapOrNull(key: String, name: Function1#lt;String, K?#gt;, item: Fields.Item#lt;T#gt;) Map#lt;K, T#gt;?
        ~ofKind(read: Function1#lt;String, T?#gt;) T
        +read(record: Stored.Record, read: Function1#lt;Fields, T#gt;)$ Fields.Read#lt;T#gt;
        +record(key: String, read: Function1#lt;Fields, T#gt;) T
        +recordOrNull(key: String, read: Function1#lt;Fields, T#gt;) T?
        +text(key: String) String
        +textOrNull(key: String) String?
        +truth(key: String) Boolean
        +truthOrNull(key: String) Boolean?
        +value(key: String, read: Function1#lt;String, T?#gt;) T
        +valueOrNull(key: String, read: Function1#lt;String, T?#gt;) T?
        +whole(key: String) Int
        +wholeOrNull(key: String) Int?
    }
    class `Fields.Item`~out T~ {
        +list(item: Fields.Item#lt;T#gt;)$ Fields.Item#lt;List#lt;T#gt;#gt;
        +longWhole: Fields.Item#lt;Long#gt;$
        +map(name: Function1#lt;String, K?#gt;, item: Fields.Item#lt;T#gt;)$ Fields.Item#lt;Map#lt;K, T#gt;#gt;
        ~read(stored: Stored?, at: String) T
        +record(read: Function1#lt;Fields, T#gt;)$ Fields.Item#lt;T#gt;
        +text: Fields.Item#lt;String#gt;$
        +truth: Fields.Item#lt;Boolean#gt;$
        +value(read: Function1#lt;String, T?#gt;)$ Fields.Item#lt;T#gt;
        +whole: Fields.Item#lt;Int#gt;$
    }
    class `Fields.Read`~out T~ {
        <<sealed interface>>
    }
    class `Fields.Read.Refused` {
        <<data>>
        +flaw: SaveFlaw
    }
    class `Fields.Read.Value`~out T~ {
        <<data>>
        +value: T
    }
    class `Flawed` {
        +flaw: SaveFlaw
    }
    class `Stored` {
        <<sealed interface>>
    }
    class `Stored.Listed` {
        +items: List#lt;Stored#gt;
    }
    class `Stored.None` {
        <<data object>>
    }
    class `Stored.Record` {
        +fields: Map#lt;String, Stored#gt;
    }
    class `Stored.Text` {
        <<data>>
        +text: String
    }
    class `Stored.Truth` {
        <<data>>
        +truth: Boolean
    }
    class `Stored.Unreadable` {
        <<data object>>
    }
    class `Stored.Whole` {
        <<data>>
        +whole: Long
    }
    `Fields.Read` <|.. `Fields.Read.Refused` : Fields.Read#lt;Nothing#gt;
    `Fields.Read` <|.. `Fields.Read.Value` : Fields.Read#lt;T#gt;
    `Stored` <|.. `Stored.Listed`
    `Stored` <|.. `Stored.None`
    `Stored` <|.. `Stored.Record`
    `Stored` <|.. `Stored.Text`
    `Stored` <|.. `Stored.Truth`
    `Stored` <|.. `Stored.Unreadable`
    `Stored` <|.. `Stored.Whole`
    `Fields.Item` --> `Stored` : reading
    `Fields` --> `Stored.Record` : record
    `Stored.Listed` --> `Stored` : items
    `Stored.Record` --> `Stored` : fields
```
