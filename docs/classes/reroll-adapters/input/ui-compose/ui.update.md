# `ui.update`

The classes of `com.yonatankarp.reroll.ui.update`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `UpdateCases` {
        +check: CheckForUpdate
        +install: InstallUpdate
    }
    class `UpdateHolder` {
        +cancel() Unit
        +install() Unit
        +later() Unit
        +screen: StateFlow#lt;UpdateScreen#gt;
    }
    class `UpdateScreen` {
        <<sealed interface>>
    }
    class `UpdateScreen.HandedOver` {
        <<data object>>
    }
    class `UpdateScreen.Installing` {
        <<data>>
        +update: Update
    }
    class `UpdateScreen.Offered` {
        <<data>>
        +update: Update
    }
    class `UpdateScreen.Quiet` {
        <<data object>>
    }
    class `UpdateScreen.Refused` {
        <<data>>
        +notice: Notice
    }
    `UpdateScreen` <|.. `UpdateScreen.HandedOver`
    `UpdateScreen` <|.. `UpdateScreen.Installing`
    `UpdateScreen` <|.. `UpdateScreen.Offered`
    `UpdateScreen` <|.. `UpdateScreen.Quiet`
    `UpdateScreen` <|.. `UpdateScreen.Refused`
    `UpdateHolder` --> `UpdateCases` : cases
    `UpdateHolder` --> `UpdateScreen` : screen, shown
```
