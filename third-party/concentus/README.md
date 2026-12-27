# Concentus

A pure Java port of libopus, the Opus reference codec, by Logan Stromberg. The desktop game decodes its Ogg Opus
sounds with it (`kotlin/docs/ui-decisions.md`, decision 11).

- **Upstream**: https://github.com/lostromb/concentus, the Java port in its `Java/Concentus/src/main/java`.
- **Pinned commit**: `9edc8dcd3ae9f3fa4793c03ff3caeaec1add42c5` (2026-11-17, "Fix silent output for Hybrid packets
  decoded below 48kHz (#67) (#69)").
- **Licence**: BSD 3-clause, in `LICENSE` beside this file, copied from the upstream repository's root. Each source
  file keeps its own copyright header.
- **Changes**: none. `src/main/java/org/concentus` is the upstream folder copied as it is; only `build.gradle.kts` and
  this README are ours, and the repository's Git keeps the files' line ends as LF where upstream has CRLF. Not the
  orphaned `io.github.jaredmdobson:concentus` jar.

To update: clone the upstream, check out the new commit, replace `src/main/java/org/concentus` with its
`Java/Concentus/src/main/java/org/concentus`, compare `LICENSE`, and change the commit above and the notice in the
repository's `THIRD_PARTY_NOTICES.md`.
