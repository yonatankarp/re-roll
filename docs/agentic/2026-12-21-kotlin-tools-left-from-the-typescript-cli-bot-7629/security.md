# Security review: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| | |
|---|---|
| Ticket | `t-mxx2q9rx-7629` |
| Rounds | 2 |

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

## Round 1: passed

2026-12-21 19:44:49 UTC · strong (high), opus

I found nothing blocking, so the change looks safe to ship. Each external program (ffmpeg, espeak-ng, gh) gets a list of arguments, not a shell line. Text goes to espeak-ng and audio to ffmpeg through standard input. Index keys must fully match a strict clip-name pattern before anything is deleted, so `../escape.ogg` is refused. Every model download is checked against its pinned SHA-256 before it is written. The `--publish` repository name is checked against a pattern before any gh call. Store parts may not be hidden, `..` or symlinks, and every zip passes the app's own install check, which refuses climbing paths. I have one suggestion: the private-content check is weaker than the TypeScript tool's.

### Trigger

- kotlin/docs/classes/reroll-adapters/output/content-yaml/yaml.document.md: +[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-tools/cli/tools.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-tools/cli/tools.narration.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-tools/cli/tools.store.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- kotlin/reroll-app/headless/src/jvmTest/kotlin/com/yonatankarp/reroll/headless/BotProgramTest.kt: +        // Java notes these on the error stream ("Picked up ..."): a sandbox or IDE that sets them would fail the test.
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +    // The tokenizer is JSON, which the document reader reads as it is.
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +        val bad = ToolError("The model's tokenizer.json has no vocabulary")
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +        val tokenizer = yamlDocument(file("tokenizer.json")) as? Map<*, *>
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +        val vocab = (tokenizer?.get("model") as? Map<*, *>)?.get("vocab") as? Map<*, *> ?: throw bad
- kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Kokoro.kt: +    private fun spoken(tokens: List<Long>, styles: FloatBuffer): FloatArray {
- reviewer: Adds shell-outs to gh, ffmpeg and espeak-ng, model downloads over HTTP, index-driven file deletion under narration/, and zip packing from user-supplied paths.

### Suggestions

- **A plugin's `distribution` value isn't checked, so a misspelt private plugin passes the public-repo guard** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/store/StorePacker.kt:162`): `plugin()` reads `distribution` with `toString()` and accepts any value. `publish()` then refuses a public repository only when the value is exactly "private". The TypeScript tool's store index uses a zod enum (`shipped` | `private`), so `distribution: Private` or `privat` fails there. The Kotlin install check (`zipRefusal` → `planInstall`) doesn't read the manifest either. So a private book plugin whose manifest has a typo or the wrong case would pass the guard, and `storePack --publish owner/public-repo` would upload non-redistributable book content to a public release. This needs the owner's own manifest to be wrong, so it isn't an attack from outside, but it weakens a guard the TypeScript tool enforced. — Fix: In `plugin()`, refuse any `distribution` other than `shipped` or `private` with a ToolError that names the file, the same set the app's ManifestReader DISTRIBUTIONS allows. Or run the manifest through the content-yaml manifest reader.
