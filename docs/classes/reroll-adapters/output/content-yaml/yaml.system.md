# `yaml.system`

The classes of `com.yonatankarp.reroll.yaml.system`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Found` {
        +flaws: List#lt;Flaw#gt;
        +notPlayed: List#lt;NotPlayedYet#gt;
        +refusing: List#lt;NotPlayedYet#gt;
    }
    class `Keys` {
        +allPlayed: Boolean
        +entry(item: Yaml, keys: Function1#lt;Keys, T?#gt;)$ Decoded#lt;T#gt;
        +has(key: String) Boolean
        +leaveTheRest() Unit
        +map(keys: Function1#lt;Keys, T?#gt;)$ Function3#lt;Yaml?, String, Found, T?#gt;
        +notPlayed(keys: Array#lt;out String#gt;) Unit
        +notPlayedWhenTrue(keys: Array#lt;out String#gt;) Unit
        +optional(key: String, reads: Function3#lt;Yaml?, String, Found, T?#gt;) T?
        +refuse(key: String, problem: Problem) Nothing?
        +refuseAt(key: String, piece: String) Nothing?
        +refuseWhole(problem: Problem) Nothing?
        +refusingNotPlayed(keys: Array#lt;out String#gt;) Unit
        +required(key: String, reads: Function3#lt;Yaml?, String, Found, T?#gt;) T?
        +tellAt(key: String, piece: String) Nothing?
        +tellWhole(piece: String) Nothing?
        +told: Int
        +written(key: String) Yaml?
        +writtenKeys: List#lt;String#gt;
        +writtenNumber(key: String) Double?
        +writtenText(key: String) String?
    }
    class `Values` {
        <<object>>
        +checked(reads: Function3#lt;Yaml?, String, Found, T?#gt;) Function3#lt;Yaml?, String, Found, Yaml?#gt;
        +contentId: Function3#lt;Yaml?, String, Found, ContentId?#gt;
        +list(item: Function3#lt;Yaml?, String, Found, T?#gt;, atLeastOne: Boolean) Function3#lt;Yaml?, String, Found, List#lt;T#gt;?#gt;
        +oneOf(options: Map#lt;String, T#gt;) Function3#lt;Yaml?, String, Found, T?#gt;
        +oneOf(options: Map#lt;String, T#gt;, unplayed: Set#lt;String#gt;) Function3#lt;Yaml?, String, Found, T?#gt;
        +text: Function3#lt;Yaml?, String, Found, String?#gt;
        +trueOrFalse: Function3#lt;Yaml?, String, Found, Boolean?#gt;
        +whole(least: Int, most: Int?) Function3#lt;Yaml?, String, Found, Int?#gt;
        +words: Function3#lt;Yaml?, String, Found, String?#gt;
    }
    `Keys` --> `Found` : found
    `Values` --> `Found` : contentId, text, trueOrFalse, words
```
