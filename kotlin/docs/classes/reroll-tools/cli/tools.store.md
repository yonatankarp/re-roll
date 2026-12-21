# `tools.store`

The classes of `com.yonatankarp.reroll.tools.store`, in `reroll-tools/cli`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `GhCli` {
        +assetDigests(repo: String, tag: String) Map#lt;String, String#gt;
        +createRelease(repo: String, tag: String) Unit
        +isPrivate(repo: String) Boolean
        +releaseExists(repo: String, tag: String) Boolean
        +upload(repo: String, tag: String, file: Path) Unit
    }
    class `GitHub` {
        <<interface>>
        +assetDigests(repo: String, tag: String)* Map#lt;String, String#gt;
        +createRelease(repo: String, tag: String)* Unit
        +isPrivate(repo: String)* Boolean
        +releaseExists(repo: String, tag: String)* Boolean
        +upload(repo: String, tag: String, file: Path)* Unit
    }
    class `PackedStore` {
        +index: String
        +packages: List#lt;StorePackage#gt;
        +unpacked: List#lt;String#gt;
        +untagged: List#lt;String#gt;
        +zips: Map#lt;String, ByteArray#gt;
    }
    class `Plugin` {
        <<data>>
        +distribution: String
        +id: String
        +kind: String
        +requires: List#lt;String#gt;
        +version: String
    }
    class `StorePackage` {
        <<data>>
        +file: String
        +id: String
        +parts: List#lt;String#gt;
        +plugins: List#lt;Plugin#gt;
        +sha256: String
        +size: Int
        +title: String
    }
    `GitHub` <|.. `GhCli`
    `PackedStore` --> `StorePackage` : packages
    `StorePackage` --> `Plugin` : plugins
```
