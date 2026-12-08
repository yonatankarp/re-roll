# `application.port.input.update`

The classes of `com.yonatankarp.reroll.application.port.input.update`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `CheckForUpdate` {
        <<interface>>
        +invoke()* Checked
    }
    class `Checked` {
        <<sealed interface>>
    }
    class `Checked.Failed` {
        <<data>>
        +said: String
    }
    class `Checked.Ready` {
        <<data>>
        +update: Update
    }
    class `Checked.UpToDate` {
        <<data object>>
    }
    class `InstallUpdate` {
        <<interface>>
        +invoke(update: Update)* Installed
    }
    class `Installed` {
        <<sealed interface>>
    }
    class `Installed.Failed` {
        <<data>>
        +said: String
    }
    class `Installed.HandedOver` {
        <<data object>>
    }
    class `Installed.Tampered` {
        <<data object>>
    }
    class `Installer` {
        <<data>>
        +platform: Platform
        +sha256: String
        +size: Long
        +url: String
    }
    class `Platform` {
        <<enum>>
        MAC_ARM64
        MAC_X64
        WINDOWS_X64
        LINUX_X64_DEB
        LINUX_X64_RPM
    }
    class `Update` {
        <<data>>
        +installer: Installer
        +version: Version
    }
    `Checked` <|.. `Checked.Failed`
    `Checked` <|.. `Checked.Ready`
    `Checked` <|.. `Checked.UpToDate`
    `Installed` <|.. `Installed.Failed`
    `Installed` <|.. `Installed.HandedOver`
    `Installed` <|.. `Installed.Tampered`
    `Checked.Ready` --> `Update` : update
    `Installer` --> `Platform` : platform
    `Update` --> `Installer` : installer
```
