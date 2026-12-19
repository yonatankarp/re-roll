# `kernel.decision`

The classes of `com.yonatankarp.reroll.kernel.decision`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Decision`~out F : Frame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +accepts(answer: Option.Id) Boolean
        +actor: ActorId
        +answered(answer: Option.Id) F
        +id: String
        +invoke(id: String, actor: ActorId, prompt: String, options: List#lt;Option#gt;, resume: R, revisable: Boolean, text: TextAnswer?)$ Decision#lt;F, R#gt;
        +options: List#lt;Option#gt;
        +prompt: String
        +resume: R
        +revisable: Boolean
        +takes(answer: Option.Id) Boolean
        +text: TextAnswer?
    }
    class `Next`~out F : Frame, out R : Resume#lt;F#gt;~ {
        <<sealed interface>>
    }
    class `Next.Ask`~out F : Frame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    class `Next.Run`~out F : Frame~ {
        <<data>>
        +frame: F
    }
    class `Option` {
        <<data>>
        value Id(value: String)
        +id: Option.Id
        +label: String
    }
    class `Resume`~out F : Frame~ {
        <<interface>>
        +answered(answer: Option.Id)* F
    }
    class `TextAnswer` {
        <<data>>
        +label: String
        +maxLength: Int
        +takes(text: String) Boolean
    }
    `Next` <|.. `Next.Ask` : Next#lt;F, R#gt;
    `Next` <|.. `Next.Run` : Next#lt;F, Nothing#gt;
    `Decision` --> `Option` : options
    `Decision` --> `TextAnswer` : text
    `Next.Ask` --> `Decision` : decision
```
