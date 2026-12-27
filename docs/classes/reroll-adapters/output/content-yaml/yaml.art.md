# `yaml.art`

The classes of `com.yonatankarp.reroll.yaml.art`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ClassPictures` {
        +NONE: ClassPictures$
        +of(characterClass: ContentId, species: ContentId?) PicturePath?
    }
    class `ClassPictures.Picture` {
        +classes: Set#lt;ContentId#gt;
        +path: PicturePath
        +primary: Boolean
        +species: Set#lt;ContentId#gt;
    }
    class `Credits` {
        <<sealed interface>>
        +of(credits: Yaml?)$ Credits
    }
    class `Credits.Credit` {
        +author: String
        +changes: String?
        +file: String
        +licence: Credits.Licence
        +line: String
        +source: String
        +title: String
    }
    class `Credits.Licence` {
        <<enum>>
        Cc0
        CcBy3
        CcBy4
        PublicDomain
        +words: String
        +written: String
    }
    class `Credits.Malformed` {
        +at: String
        +problem: String
    }
    class `Credits.Read` {
        +credits: List#lt;Credits.Credit#gt;
    }
    class `FilePictureSource` {
        +read(path: PicturePath) Picture
    }
    `Credits` <|.. `Credits.Malformed`
    `Credits` <|.. `Credits.Read`
    `PictureSource` <|.. `FilePictureSource`
    `ClassPictures` *-- `ClassPictures.Picture` : pictures
    `Credits.Credit` --> `Credits.Licence` : licence
    `Credits.Read` --> `Credits.Credit` : credits
```
