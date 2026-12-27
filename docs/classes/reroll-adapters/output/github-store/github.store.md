# `github.store`

The classes of `com.yonatankarp.reroll.github.store`, in `reroll-adapters/output/github-store`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `GitHubStore` {
        +download(repo: StoreRepo, token: String?, pkg: IndexedPackage) Downloaded
        +index(repo: StoreRepo, token: String?) StoreIndex
    }
    class `KeptTokens` {
        +forget(repo: StoreRepo) Unit
        +keep(repo: StoreRepo, token: String) TokenKept
        +kept(repo: StoreRepo) TokenKept
        +token(repo: StoreRepo) String?
    }
    class `Keychain` {
        <<interface>>
        +delete(name: String)* Unit
        +read(name: String)* String?
        +write(name: String, token: String)* Unit
    }
    class `StoreInstallsFile` {
        +installed() Map#lt;PackageId, InstalledFrom#gt;
        +keep(pkg: PackageId, repo: StoreRepo, sha256: String) Unit
    }
    class `StoreListFile` {
        +keep(repos: List#lt;StoreRepo#gt;) Unit
        +repos() List#lt;StoreRepo#gt;
    }
    class `SystemKeychain` {
        +delete(name: String) Unit
        +read(name: String) String?
        +write(name: String, token: String) Unit
    }
    `Keychain` <|.. `SystemKeychain`
    `StoreInstalls` <|.. `StoreInstallsFile`
    `StoreList` <|.. `StoreListFile`
    `StoreShelves` <|.. `GitHubStore`
    `StoreTokens` <|.. `KeptTokens`
    `KeptTokens` --> `Keychain` : keychain
```
