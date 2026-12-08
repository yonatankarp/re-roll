# `github.release`

The classes of `com.yonatankarp.reroll.github.release`, in `reroll-adapters/output/github-releases`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Body.Part.Broken` {
        +cause: Throwable
    }
    class `Body.Part.Bytes` {
        +buffers: List#lt;ByteBuffer#gt;
    }
    class `Body.Part.End` {
        <<data object>>
    }
    class `GitHubReleases` {
        +download(installer: Installer) Downloaded
        +latest() Latest
    }
    class `ReleaseKey` {
        +parse(text: String)$ ReleaseKey?
        +signs(bytes: ByteArray, signature: ByteArray) Boolean
    }
    `Body.Part` <|.. `Body.Part.Broken`
    `Body.Part` <|.. `Body.Part.Bytes`
    `Body.Part` <|.. `Body.Part.End`
    `ReleaseSource` <|.. `GitHubReleases`
    `GitHubReleases` --> `ReleaseKey` : key
```
