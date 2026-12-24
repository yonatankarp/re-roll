# `application.port.input.store`

The classes of `com.yonatankarp.reroll.application.port.input.store`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AddStore` {
        <<interface>>
        +invoke(repo: String, token: String)* StoreAdded
    }
    class `ForgetToken` {
        <<interface>>
        +invoke(repo: StoreRepo)* Unit
    }
    class `InstallPackage` {
        <<interface>>
        +invoke(repo: StoreRepo, pkg: PackageId)* PackageInstalled
    }
    class `ListStores` {
        <<interface>>
        +invoke()* List#lt;ListedStore#gt;
    }
    class `ListedStore` {
        <<data>>
        +offer: StoreOffer
        +repo: StoreRepo
        +token: TokenKept
    }
    class `OfferedPackage` {
        <<data>>
        +id: PackageId
        +kinds: List#lt;PackageKind#gt;
        +size: Long
        +status: PackageStatus
        +title: String
    }
    class `PackageId` {
        <<value>>
        +of(text: String)$ PackageId
        +parse(text: String)$ PackageId?
        +value: String
    }
    class `PackageInstalled` {
        <<sealed interface>>
    }
    class `PackageInstalled.Installed` {
        <<data>>
        +titles: List#lt;String#gt;
    }
    class `PackageInstalled.Refused` {
        <<data>>
        +said: String
        +titles: List#lt;String#gt;
    }
    class `PackageKind` {
        <<enum>>
        Adventure
        Rules
        World
        Art
        Library
    }
    class `PackageStatus` {
        <<enum>>
        Install
        Update
        Installed
    }
    class `RemoveStore` {
        <<interface>>
        +invoke(repo: StoreRepo)* Unit
    }
    class `StoreAdded` {
        <<sealed interface>>
    }
    class `StoreAdded.Added` {
        <<data>>
        +repo: StoreRepo
        +token: TokenKept
    }
    class `StoreAdded.NotARepo` {
        <<data object>>
    }
    class `StoreAdded.NotAToken` {
        <<data object>>
    }
    class `StoreOffer` {
        <<sealed interface>>
    }
    class `StoreOffer.Read` {
        <<data>>
        +packages: List#lt;OfferedPackage#gt;
    }
    class `StoreOffer.Unread` {
        <<data>>
        +said: String
        +tokenRefused: Boolean
    }
    class `StoreRepo` {
        <<value>>
        +of(text: String)$ StoreRepo
        +parse(text: String)$ StoreRepo?
        +value: String
    }
    class `TokenKept` {
        <<enum>>
        None
        InKeychain
        UntilClosed
    }
    `PackageInstalled` <|.. `PackageInstalled.Installed`
    `PackageInstalled` <|.. `PackageInstalled.Refused`
    `StoreAdded` <|.. `StoreAdded.Added`
    `StoreAdded` <|.. `StoreAdded.NotARepo`
    `StoreAdded` <|.. `StoreAdded.NotAToken`
    `StoreOffer` <|.. `StoreOffer.Read`
    `StoreOffer` <|.. `StoreOffer.Unread`
    `ListedStore` --> `StoreOffer` : offer
    `ListedStore` --> `StoreRepo` : repo
    `ListedStore` --> `TokenKept` : token
    `OfferedPackage` --> `PackageId` : id
    `OfferedPackage` --> `PackageKind` : kinds
    `OfferedPackage` --> `PackageStatus` : status
    `StoreAdded.Added` --> `StoreRepo` : repo
    `StoreAdded.Added` --> `TokenKept` : token
    `StoreOffer.Read` --> `OfferedPackage` : packages
```
