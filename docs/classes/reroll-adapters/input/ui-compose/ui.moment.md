# `ui.moment`

The classes of `com.yonatankarp.reroll.ui.moment`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ShopTab` {
        <<enum>>
        Buy
        Sell
        +label: String
        +none: String
        +other: ShopTab
        +waresOf(shop: Shop) List#lt;Shop.Ware#gt;
    }
```
