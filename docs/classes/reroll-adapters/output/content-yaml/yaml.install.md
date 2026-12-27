# `yaml.install`

The classes of `com.yonatankarp.reroll.yaml.install`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Listing` {
        <<sealed interface>>
        +of(zip: ByteArray, most: Long)$ Listing
    }
    class `Listing.NotAZip` {
        <<data object>>
    }
    class `Listing.Read` {
        +manifests: Map#lt;String, ByteArray#gt;
        +sizes: Map#lt;String, Long#gt;
    }
    class `Listing.TooBig` {
        <<data object>>
    }
    class `Part` {
        +files: Map#lt;String, String#gt;
        +folder: PartFolder
        +name: String
        +shared: Boolean
        +where: String
    }
    class `PartFolder` {
        <<enum>>
        Adventures
        Rules
        Worlds
        Assets
        Library
        +kind: Kind?
        +named(word: String?)$ PartFolder?
        +of(kind: Kind)$ PartFolder
        +types: Set#lt;String#gt;
        +word: String
    }
    class `Planned` {
        <<sealed interface>>
    }
    class `Planned.Ready` {
        +parts: List#lt;Part#gt;
    }
    class `Planned.Refused` {
        <<data>>
        +said: String
    }
    class `Unpacked` {
        <<sealed interface>>
    }
    class `Unpacked.Done` {
        <<data object>>
    }
    class `Unpacked.Refused` {
        <<data>>
        +said: String
    }
    class `ZipInstaller` {
        +install(zip: ByteArray) ZipInstalled
    }
    `ContentInstaller` <|.. `ZipInstaller`
    `Listing` <|.. `Listing.NotAZip`
    `Listing` <|.. `Listing.Read`
    `Listing` <|.. `Listing.TooBig`
    `Planned` <|.. `Planned.Ready`
    `Planned` <|.. `Planned.Refused`
    `Unpacked` <|.. `Unpacked.Done`
    `Unpacked` <|.. `Unpacked.Refused`
    `Part` --> `PartFolder` : folder
    `Planned.Ready` --> `Part` : parts
```
