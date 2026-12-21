# Approvals: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

What the agent asked to do that needed a human, and the answer.

| Time | Tool | Request | Answer |
|---|---|---|---|
| 2026-12-21 09:30:24 UTC | AskUserQuestion | `Narration tool (issue #293): today `npm run narrate` reads each scene aloud with Kokoro-82M through Node, then ffmpeg turns it into Ogg Opus clips plus an index. What should happen to it in the Kotlin game? / Store packing (issue #293): today `store:pack` writes a zip per package plus store.json, an` | answered ({"Narration tool (issue #293): today `npm run narrate` reads each scene aloud with Kokoro-82M through Node, then ffmpeg turns it into Ogg Opus clips plus an index. What should happen to it in the Kotlin game?":"Port to Gradle (Recommended)","Store packing (issue #293): today `store:pack` writes a zi) |
| 2026-12-21 09:33:09 UTC | AskUserQuestion | `Narration clip format: the TypeScript `narrate` actually writes MP3 clips at 48 kbps (named `<voice>/<text hash>.mp3`, listed in `narration/index.yaml`), but issue #293 says Ogg Opus. Which format should the Kotlin narration tool write?` | answered ({"Narration clip format: the TypeScript `narrate` actually writes MP3 clips at 48 kbps (named `<voice>/<text hash>.mp3`, listed in `narration/index.yaml`), but issue #293 says Ogg Opus. Which format should the Kotlin narration tool write?":"Ogg Opus, as the issue says (Recommended)"}) |
