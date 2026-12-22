# `importer.model`

The classes of `com.yonatankarp.reroll.importer.model`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `LlamaClient` {
        +DEFAULT_TIMEOUT: Duration$
        +complete(request: ModelRequest) ModelResponse
    }
    class `ModelClient` {
        <<interface>>
        +complete(request: ModelRequest)* ModelResponse
    }
    class `ModelFailure`
    class `ModelRequest` {
        <<data>>
        +maxTokens: Int
        +prompt: String
        +schema: Value
        +seed: Int
        +system: String
        +temperature: Double
    }
    class `ModelResponse` {
        <<data>>
        +finishReason: String
        +text: String
    }
    `ModelClient` <|.. `LlamaClient`
```
