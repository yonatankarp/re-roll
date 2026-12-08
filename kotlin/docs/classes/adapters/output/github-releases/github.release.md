# `github.release`

The classes of `com.yonatankarp.reroll.github.release`, in `adapters/output/github-releases`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `GitHubReleases` {
        +download(installer: Installer) Downloaded
        +latest() Latest
    }
    class `ReleaseKey` {
        +of(text: String)$ ReleaseKey
        +parse(text: String)$ ReleaseKey?
        +signs(bytes: ByteArray, signature: String) Boolean
    }
    `ReleaseSource` <|.. `GitHubReleases`
    `GitHubReleases` --> `ReleaseKey` : key
```
