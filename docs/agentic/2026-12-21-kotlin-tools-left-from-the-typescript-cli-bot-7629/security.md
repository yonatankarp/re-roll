# Security review: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| | |
|---|---|
| Ticket | `t-mxx2q9rx-7629` |
| Rounds | 1 |

## Round 1: passed

2026-12-21 19:05:03 UTC · strong (high), opus

I found nothing exploitable, so the change looks safe to ship. Every external program (ffmpeg, espeak-ng, gh) gets its arguments as a list, not through a shell. Each value that becomes a path is checked first: narration index keys must match the `<voice>/<hex>.(ogg|mp3)` pattern, so a key like `../escape.ogg` is refused before anything is deleted. The adventure id is looked up among the folders actually listed. Package ids and store parts are checked against strict patterns, and symlinks are refused. The `--publish` repo name must look like owner/repo. Model downloads use HTTPS and are hash-checked before anything is written. The private-plugin check fails safe: anything gh reports other than "true" for `.private` is treated as a public repository, as in the TypeScript tool.

### Trigger

- kotlin/reroll-app/headless/src/jvmTest/kotlin/com/yonatankarp/reroll/headless/BotProgramTest.kt: +        // Java notes these on the error stream ("Picked up ..."): a sandbox or IDE that sets them would fail the test.
- kotlin/docs/classes/reroll-adapters/output/content-yaml/yaml.document.md: +[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-tools/cli/tools.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-tools/cli/tools.narration.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-tools/cli/tools.store.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +    // The tokenizer is JSON, which the document reader reads as it is.
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +        val bad = ToolError("The model's tokenizer.json has no vocabulary")
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +        val tokenizer = yamlDocument(file("tokenizer.json")) as? Map<*, *>
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +        val vocab = (tokenizer?.get("model") as? Map<*, *>)?.get("vocab") as? Map<*, *> ?: throw bad
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +    private fun spoken(tokens: List<Long>, styles: FloatBuffer): FloatArray {
- reviewer: It starts external programs (ffmpeg, espeak-ng, gh), downloads model files over HTTPS, and writes and deletes files at paths taken from index keys and manifest parts.

No findings.
