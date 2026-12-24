# `ui.store`

The classes of `com.yonatankarp.reroll.ui.store`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `FieldRefusal` {
        <<enum>>
        NotARepo
        NotAToken
        +words: String
    }
    class `StoreCases` {
        +add: AddStore
        +forget: ForgetToken
        +install: InstallPackage
        +list: ListStores
        +remove: RemoveStore
    }
    class `StoreHolder` {
        +add() Unit
        +askToRemove(repo: StoreRepo) Unit
        +backToList() Unit
        +forgetToken(repo: StoreRepo) Unit
        +install(repo: StoreRepo, pkg: PackageId) Unit
        +keep() Unit
        +open(repo: StoreRepo) Unit
        +openAdding() Unit
        +remove() Unit
        +retry() Unit
        +screen: StateFlow#lt;StoreScreen#gt;
        +useToken(repo: StoreRepo) Unit
        +writeRepo(text: String) Unit
        +writeToken(text: String) Unit
    }
    class `StoreIntents` {
        +add: Function0#lt;Unit#gt;
        +askToRemove: Function1#lt;StoreRepo, Unit#gt;
        +backToList: Function0#lt;Unit#gt;
        +forgetToken: Function1#lt;StoreRepo, Unit#gt;
        +install: Function2#lt;StoreRepo, PackageId, Unit#gt;
        +keep: Function0#lt;Unit#gt;
        +open: Function1#lt;StoreRepo, Unit#gt;
        +openAdding: Function0#lt;Unit#gt;
        +remove: Function0#lt;Unit#gt;
        +retry: Function0#lt;Unit#gt;
        +useToken: Function1#lt;StoreRepo, Unit#gt;
        +writeRepo: Function1#lt;String, Unit#gt;
        +writeToken: Function1#lt;String, Unit#gt;
    }
    class `StorePage` {
        <<sealed interface>>
    }
    class `StorePage.Adding` {
        <<data object>>
    }
    class `StorePage.Opened` {
        <<data>>
        +repo: StoreRepo
    }
    class `StoreScreen` {
        <<sealed interface>>
    }
    class `StoreScreen.Failed` {
        <<data>>
        +attempt: Int
        +notice: Notice
    }
    class `StoreScreen.Listed` {
        <<data>>
        +busy: Boolean
        +failure: Notice?
        +installing: PackageId?
        +opened: ListedStore?
        +page: StorePage?
        +refusal: FieldRefusal?
        +removing: StoreRepo?
        +repo: String
        +shown: StorePage
        +stores: List#lt;ListedStore#gt;
        +token: String
        +told: String?
    }
    class `StoreScreen.Listing` {
        <<data object>>
    }
    `StorePage` <|.. `StorePage.Adding`
    `StorePage` <|.. `StorePage.Opened`
    `StoreScreen` <|.. `StoreScreen.Failed`
    `StoreScreen` <|.. `StoreScreen.Listed`
    `StoreScreen` <|.. `StoreScreen.Listing`
    `StoreHolder` --> `StoreCases` : cases
    `StoreHolder` --> `StoreScreen` : screen, shown
    `StoreScreen.Listed` --> `FieldRefusal` : refusal
    `StoreScreen.Listed` --> `StorePage` : page, shown
```
