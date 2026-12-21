# `dnd.shop`

The classes of `com.yonatankarp.reroll.dnd.shop`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Merchant` {
        <<value>>
        +of(name: String)$ Merchant
        +parse(name: String)$ Merchant?
    }
    class `Shop` {
        +discount: Int
        +merchant: Merchant
        +priceOf(stock: Shop.Stock, item: Item) Coins?
        +stock: List#lt;Shop.Stock#gt;
    }
    class `Shop.Stock` {
        <<data>>
        +item: ContentId
        +price: Coins?
        +quantity: Int?
    }
    `Shop` *-- `Shop.Stock` : stock
    `Shop` --> `Merchant` : merchant
```
