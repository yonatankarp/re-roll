# Verification: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-21 09:52:56 UTC | full check | build | failed | 1 | 91.1s |
| 2 | 2026-12-21 09:54:29 UTC | full check | after fix 1 | failed | 1 | 89.0s |
| 3 | 2026-12-21 10:23:54 UTC | full check | build | failed | 1 | 81.9s |
| 4 | 2026-12-21 10:25:09 UTC | full check | after fix 1 | failed | 1 | 71.0s |
| 5 | 2026-12-21 11:07:00 UTC | full check | after fix 3 | timed out | - | 900.0s |
| 6 | 2026-12-21 11:23:59 UTC | full check | after fix 3 | failed | 1 | 763.9s |
| 7 | 2026-12-21 12:24:02 UTC | full check | after fix 3 | timed out | - | 1800.0s |
| 8 | 2026-12-21 13:02:26 UTC | full check | after fix 3 | passed | 0 | 517.4s |
| 9 | 2026-12-21 14:50:07 UTC | full check | build | failed | 1 | 656.8s |
| 10 | 2026-12-21 14:52:47 UTC | full check | after fix 1 | passed | 0 | 77.5s |
| 11 | 2026-12-21 15:26:14 UTC | full check | build | passed | 0 | 93.8s |
| 12 | 2026-12-21 15:40:30 UTC | full check | build | passed | 0 | 109.8s |
| 13 | 2026-12-21 18:36:21 UTC | full check | build | passed | 0 | 98.6s |
| 14 | 2026-12-21 18:49:59 UTC | full check | build | passed | 0 | 91.0s |
| 15 | 2026-12-21 18:57:39 UTC | full check | build | passed | 0 | 77.0s |
| 16 | 2026-12-21 19:03:13 UTC | full check | build | passed | 0 | 93.0s |
| 17 | 2026-12-21 19:41:41 UTC | full check | build | passed | 0 | 72.5s |

## Run 1

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test && npm run ui:build && ./kotlin/gradlew -p kotlin check`

End of the output:

```

> re-roll@0.1.0 typecheck
> tsc -p tsconfig.core.json && tsc -p tsconfig.tools.json && tsc -p tsconfig.test.json && tsc -p tsconfig.ui.json


> re-roll@0.1.0 lint
> eslint .


> re-roll@0.1.0 format:check
> prettier --check .

Checking formatting...
All matched files use Prettier code style!

> re-roll@0.1.0 check-pack
> node app/cli/check-pack.ts

[srd52] plugins/rules/srd52/monsters/srd.yaml: 53.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 307.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 308.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 309.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 310.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 311.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 312.actions.0.activation.resolution: Unrecognized key: "altDamage"
Checked 3 plugins: goblin-ambush, haunted-house, srd52
7 issues
Library coverage: no books

<sandbox_violations>
node(13160) deny(1) system-info vfs.disk-space
node(13160) deny(1) system-info vfs.disk-space
env(50363) deny(1) sysctl-read kern.iossupportversion
node(50363) deny(1) sysctl-read kern.iossupportversion
node(50363) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(50363) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(50363) deny(1) system-info vfs.disk-space
node(50363) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(50363) deny(1) system-info net.link.addr
sh(50470) deny(1) sysctl-read kern.iossupportversion
bash(50470) deny(1) sysctl-read kern.iossupportversion
env(50470) deny(1) sysctl-read kern.iossupportversion
node(50470) deny(1) sysctl-read kern.iossupportversion
node(50470) deny(1) system-info vfs.disk-space
node(50470) deny(1) system-info vfs.disk-space
env(57347) deny(1) sysctl-read kern.iossupportversion
node(57347) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(57347) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(57347) deny(1) system-info vfs.disk-space
node(57347) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(57347) deny(1) system-info vfs.disk-space
sh(57472) deny(1) sysctl-read kern.iossupportversion
node(57472) deny(1) system-info vfs.disk-space
node(57472) deny(1) system-info vfs.disk-space
node(57472) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 2

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test && npm run ui:build && ./kotlin/gradlew -p kotlin check`

End of the output:

```

> re-roll@0.1.0 typecheck
> tsc -p tsconfig.core.json && tsc -p tsconfig.tools.json && tsc -p tsconfig.test.json && tsc -p tsconfig.ui.json


> re-roll@0.1.0 lint
> eslint .


> re-roll@0.1.0 format:check
> prettier --check .

Checking formatting...
All matched files use Prettier code style!

> re-roll@0.1.0 check-pack
> node app/cli/check-pack.ts

[srd52] plugins/rules/srd52/monsters/srd.yaml: 53.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 307.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 308.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 309.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 310.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 311.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 312.actions.0.activation.resolution: Unrecognized key: "altDamage"
Checked 3 plugins: goblin-ambush, haunted-house, srd52
7 issues
Library coverage: no books

<sandbox_violations>
env(86148) deny(1) sysctl-read kern.iossupportversion
node(86148) deny(1) sysctl-read kern.iossupportversion
node(86148) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(86148) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(86148) deny(1) system-info vfs.disk-space
node(86148) deny(1) system-info vfs.disk-space
node(86148) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(86148) deny(1) system-info net.link.addr
node(86148) deny(1) system-info net.link.addr
sh(86289) deny(1) sysctl-read kern.iossupportversion
bash(86289) deny(1) sysctl-read kern.iossupportversion
env(86289) deny(1) sysctl-read kern.iossupportversion
node(86289) deny(1) sysctl-read kern.iossupportversion
node(86289) deny(1) system-info vfs.disk-space
node(86289) deny(1) system-info vfs.disk-space
node(88645) deny(1) sysctl-read kern.iossupportversion
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(88645) deny(1) system-info vfs.disk-space
node(88645) deny(1) system-info vfs.disk-space
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(88645) deny(1) system-info vfs.disk-space
node(88645) deny(1) system-info net.link.addr
node(88645) deny(1) system-info vfs.disk-space
sh(88747) deny(1) sysctl-read kern.iossupportversion
bash(88747) deny(1) sysctl-read kern.iossupportversion
node(88747) deny(1) sysctl-read kern.iossupportversion
node(88747) deny(1) system-info vfs.disk-space
node(88747) deny(1) system-info vfs.disk-space
node(88747) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 3

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check :reroll-app:headless:checkPack`

End of the output:

```
[32m 28[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/llama-client.test.ts [2m([22m[2m18 tests[22m[2m)[22m[32m 29[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/coverage.test.ts [2m([22m[2m16 tests[22m[2m)[22m[32m 26[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/trust-boundaries.test.ts [2m([22m[2m7 tests[22m[2m)[22m[32m 26[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/plugin-install.test.ts [2m([22m[2m9 tests[22m[2m)[22m[32m 20[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/manifest.test.ts [2m([22m[2m7 tests[22m[2m)[22m[32m 18[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/rulings.test.ts [2m([22m[2m14 tests[22m[2m)[22m[32m 14[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-items.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 34[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-monster-oneoffs.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 106[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-monster-actions.test.ts [2m([22m[2m43 tests[22m[2m)[22m[32m 124[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-older-books.test.ts [2m([22m[2m39 tests[22m[2m)[22m[32m 103[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-monster-fidelity.test.ts [2m([22m[2m38 tests[22m[2m)[22m[32m 175[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/run-job.test.ts [2m([22m[2m11 tests[22m[2m)[22m[32m 6[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/read-aloud.test.ts [2m([22m[2m15 tests[22m[2m)[22m[32m 6[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/dm-tools.test.ts [2m([22m[2m7 tests[22m[2m)[22m[32m 12[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/precedence.test.ts [2m([22m[2m1 test[22m[2m)[22m[32m 17[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/library.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 24[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-books.test.ts [2m([22m[2m19 tests[22m[2m)[22m[32m 50[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/families.test.ts [2m([22m[2m6 tests[22m[2m)[22m[32m 47[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/world.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/semver.test.ts [2m([22m[2m18 tests[22m[2m)[22m[32m 3[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd-originals.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 3[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/system.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 5[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd52-escape-dc.test.ts [2m([22m[2m2 tests[22m[2m)[22m[32m 15[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-class-choices.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 7[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import.test.ts [2m([22m[2m126 tests[22m[2m)[22m[33m 589[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/skills.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 2[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/glossary.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/cli.test.ts [2m([22m[2m4 tests[22m[2m)[22m[33m 3739[2mms[22m[39m
   [32m✓[39m book tool command lines [2m(4)[22m
     [33m[2m✓[22m[39m import shows its usage, and splits a source into entries[33m 1182[2mms[22m[39m
     [33m[2m✓[22m[39m import:world writes nothing where there are no books[33m 684[2mms[22m[39m
     [33m[2m✓[22m[39m narrate lists the adventures, and refuses a voice it hasn't[33m 1527[2mms[22m[39m
     [33m[2m✓[22m[39m store:pack writes a package's zip and the store's index[33m 344[2mms[22m[39m

[2m Test Files [22m [1m[32m35 passed[39m[22m[90m (35)[39m
[2m      Tests [22m [1m[32m580 passed[39m[22m[90m (580)[39m
[2m   Start at [22m 11:23:46
[2m   Duration [22m 4.31s[2m (transform 49%, import 18%, tests 16%, setup 16%)[22m

NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE

> Task :build-logic:extractPrecompiledScriptPluginPlugins UP-TO-DATE
> Task :build-logic:compilePluginsBlocks UP-TO-DATE
> Task :build-logic:generatePrecompiledScriptPluginAccessors UP-TO-DATE
> Task :build-logic:generateScriptPluginAdapters UP-TO-DATE
> Task :build-logic:compileKotlin UP-TO-DATE
> Task :build-logic:compileJava NO-SOURCE
> Task :build-logic:pluginDescriptors UP-TO-DATE
> Task :build-logic:processResources UP-TO-DATE
> Task :build-logic:classes UP-TO-DATE
> Task :build-logic:jar UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q9rx-7629/kotlin
IOException: https://dl.google.com/android/repository/addons_list-7.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-6.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-5.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-4.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-3.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-2.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-1.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
Failed to download any source lists!
IO exception while downloading manifest:
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling0(HttpURLConnection.java:1965)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling(HttpURLConnection.java:1837)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:185)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.connect(HttpsURLConnectionImpl.java:141)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.openUrl(DownloadCache.java:252)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.downloadAndCache(DownloadCache.java:629)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.openCachedUrl(DownloadCache.java:552)
	at com.android.sdklib.repository.legacy.LegacyDownloader.downloadAndStream(LegacyDownloader.java:82)
	at com.android.repository.impl.downloader.LocalFileAwareDownloader.downloadAndStream(LocalFileAwareDownloader.java:51)
	at com.android.repository.impl.manager.RemoteRepoLoaderImpl.lambda$fetchPackages$0(RemoteRepoLoaderImpl.java:149)
	at java.base/java.util.concurrent.Executors$RunnableAdapter.call(Executors.java:545)
	at java.base/java.util.concurrent.FutureTask.run(FutureTask.java:328)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at java.base/java.lang.Thread.run(Thread.java:1474)

IO exception while downloading manifest:
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling0(HttpURLConnection.java:1965)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling(HttpURLConnection.java:1837)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:185)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.connect(HttpsURLConnectionImpl.java:141)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.openUrl(DownloadCache.java:252)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.downloadAndCache(DownloadCache.java:629)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.openCachedUrl(DownloadCache.java:552)
	at com.android.sdklib.repository.legacy.LegacyDownloader.downloadAndStream(LegacyDownloader.java:82)
	at com.android.repository.impl.downloader.LocalFileAwareDownloader.downloadAndStream(LocalFileAwareDownloader.java:51)
	at com.android.repository.impl.manager.RemoteRepoLoaderImpl.lambda$fetchPackages$0(RemoteRepoLoaderImpl.java:149)
	at java.base/java.util.concurrent.Executors$RunnableAdapter.call(Executors.java:545)
	at java.base/java.util.concurrent.FutureTask.run(FutureTask.java:328)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at java.base/java.lang.Thread.run(Thread.java:1474)

Still waiting for package manifests to be fetched remotely.

FAILURE: Build failed with an exception.

* What went wrong:
Could not determine the dependencies of task ':reroll-adapters:input:ui-compose:compileAndroidMain'.
> Failed to find Build Tools revision 36.0.0

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

BUILD FAILED in 3s
10 actionable tasks: 1 executed, 9 up-to-date

<sandbox_violations>
node(6800) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6800) deny(1) system-info vfs.disk-space
node(6800) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6800) deny(1) system-info vfs.disk-space
node(6800) deny(1) system-info vfs.disk-space
node(6799) deny(1) system-info vfs.disk-space
node(6793) deny(1) system-info vfs.disk-space
node(6799) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6799) deny(1) system-info vfs.disk-space
node(6793) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6799) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6799) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6796) deny(1) system-info vfs.disk-space
node(6793) deny(1) system-info vfs.disk-space
node(6793) deny(1) system-info vfs.disk-space
node(6800) deny(1) system-info vfs.disk-space
node(6800) deny(1) system-info vfs.disk-space
node(6799) deny(1) system-info vfs.disk-space
node(7002) deny(1) sysctl-read kern.iossupportversion
node(6793) deny(1) system-info vfs.disk-space
node(6793) deny(1) system-info vfs.disk-space
node(6793) deny(1) system-info vfs.disk-space
node(6793) deny(1) system-info vfs.disk-space
node(7021) deny(1) sysctl-read kern.iossupportversion
node(6793) deny(1) system-info vfs.disk-space
node(6793) deny(1) system-info vfs.disk-space
node(7073) deny(1) sysctl-read kern.iossupportversion
node(7074) deny(1) sysctl-read kern.iossupportversion
node(7109) deny(1) sysctl-read kern.iossupportversion
node(7178) deny(1) sysctl-read kern.iossupportversion
node(7182) deny(1) sysctl-read kern.iossupportversion
node(7234) deny(1) sysctl-read kern.iossupportversion
node(6788) deny(1) system-info vfs.disk-space
node(7330) deny(1) sysctl-read kern.iossupportversion
node(7409) deny(1) sysctl-read kern.iossupportversion
node(7527) deny(1) sysctl-read kern.iossupportversion
node(7528) deny(1) sysctl-read kern.iossupportversion
node(7844) deny(1) sysctl-read kern.iossupportversion
node(7862) deny(1) sysctl-read kern.iossupportversion
node(7880) deny(1) sysctl-read kern.iossupportversion
node(7881) deny(1) sysctl-read kern.iossupportversion
node(7900) deny(1) sysctl-read kern.iossupportversion
node(7528) deny(1) system-info vfs.disk-space
node(7528) deny(1) system-info vfs.disk-space
node(7528) deny(1) system-info vfs.disk-space
node(7528) deny(1) system-info vfs.disk-space
node(8004) deny(1) sysctl-read kern.iossupportversion
node(8056) deny(1) sysctl-read kern.iossupportversion
node(8075) deny(1) sysctl-read kern.iossupportversion
node(8076) deny(1) sysctl-read kern.iossupportversion
node(8096) deny(1) sysctl-read kern.iossupportversion
node(8097) deny(1) sysctl-read kern.iossupportversion
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(8323) deny(1) sysctl-read kern.iossupportversion
node(6791) deny(1) system-info vfs.disk-space
node(6791) deny(1) system-info vfs.disk-space
node(8430) deny(1) sysctl-read kern.iossupportversion
node(8430) deny(1) system-info vfs.disk-space
node(8430) deny(1) system-info vfs.disk-space
node(6788) deny(1) system-info vfs.disk-space
node(6788) deny(1) system-info vfs.disk-space
sh(8568) deny(1) sysctl-read kern.iossupportversion
bash(8568) deny(1) sysctl-read kern.iossupportversion
uname(8570) deny(1) sysctl-read kern.iossupportversion
xargs(8573) deny(1) sysctl-read kern.iossupportversion
sed(8574) deny(1) sysctl-read kern.iossupportversion
echo(8581) deny(1) sysctl-read kern.iossupportversion
echo(8594) deny(1) sysctl-read kern.iossupportversion
java(8568) deny(1) sysctl-read kern.iossupportversion
java(8568) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(8568) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(8568) deny(1) system-info vfs.disk-space
java(8568) deny(1) system-info vfs.disk-space
java(8568) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(8568) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(8568) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(8568) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(8568) deny(1) system-info vfs.disk-space
java(8568) deny(1) system-info vfs.disk-space
java(8568) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(8568) deny(1) system-info vfs.disk-space
java(8568) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 4

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check :reroll-app:headless:checkPack`

End of the output:

```
[2m18 tests[22m[2m)[22m[32m 36[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/kokoro-files.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 65[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-items.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 34[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/dice.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 22[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-monster-fidelity.test.ts [2m([22m[2m38 tests[22m[2m)[22m[32m 193[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-older-books.test.ts [2m([22m[2m39 tests[22m[2m)[22m[32m 177[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-monster-oneoffs.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 215[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-monster-actions.test.ts [2m([22m[2m43 tests[22m[2m)[22m[32m 215[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/coverage.test.ts [2m([22m[2m16 tests[22m[2m)[22m[32m 32[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-books.test.ts [2m([22m[2m19 tests[22m[2m)[22m[32m 47[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/trust-boundaries.test.ts [2m([22m[2m7 tests[22m[2m)[22m[32m 33[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/plugin-install.test.ts [2m([22m[2m9 tests[22m[2m)[22m[32m 101[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/manifest.test.ts [2m([22m[2m7 tests[22m[2m)[22m[32m 35[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/rulings.test.ts [2m([22m[2m14 tests[22m[2m)[22m[32m 8[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/read-aloud.test.ts [2m([22m[2m15 tests[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import.test.ts [2m([22m[2m126 tests[22m[2m)[22m[33m 923[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/run-job.test.ts [2m([22m[2m11 tests[22m[2m)[22m[32m 6[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/library.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 13[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/system.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 7[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd52-escape-dc.test.ts [2m([22m[2m2 tests[22m[2m)[22m[32m 11[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/world.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 5[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/precedence.test.ts [2m([22m[2m1 test[22m[2m)[22m[32m 26[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-class-choices.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 7[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd-originals.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 3[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/dm-tools.test.ts [2m([22m[2m7 tests[22m[2m)[22m[32m 6[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/semver.test.ts [2m([22m[2m18 tests[22m[2m)[22m[32m 3[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/glossary.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 3[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/skills.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 2[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/cli.test.ts [2m([22m[2m4 tests[22m[2m)[22m[33m 3547[2mms[22m[39m
   [32m✓[39m book tool command lines [2m(4)[22m
     [33m[2m✓[22m[39m import shows its usage, and splits a source into entries[33m 1794[2mms[22m[39m
     [33m[2m✓[22m[39m import:world writes nothing where there are no books[33m 689[2mms[22m[39m
     [33m[2m✓[22m[39m narrate lists the adventures, and refuses a voice it hasn't[33m 790[2mms[22m[39m

[2m Test Files [22m [1m[32m35 passed[39m[22m[90m (35)[39m
[2m      Tests [22m [1m[32m580 passed[39m[22m[90m (580)[39m
[2m   Start at [22m 11:25:03
[2m   Duration [22m 3.92s[2m (import 30%, tests 26%, transform 23%, setup 21%)[22m

NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q9rx-7629/kotlin

> Task :build-logic:extractPrecompiledScriptPluginPlugins UP-TO-DATE
> Task :build-logic:compilePluginsBlocks UP-TO-DATE
> Task :build-logic:generatePrecompiledScriptPluginAccessors UP-TO-DATE
> Task :build-logic:generateScriptPluginAdapters UP-TO-DATE
> Task :build-logic:compileKotlin UP-TO-DATE
> Task :build-logic:compileJava NO-SOURCE
> Task :build-logic:pluginDescriptors UP-TO-DATE
> Task :build-logic:processResources UP-TO-DATE
> Task :build-logic:classes UP-TO-DATE
> Task :build-logic:jar UP-TO-DATE
IOException: https://dl.google.com/android/repository/addons_list-7.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-6.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-5.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-4.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-3.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-2.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
IOException: https://dl.google.com/android/repository/addons_list-1.xml
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
Failed to download any source lists!
IO exception while downloading manifest:
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling0(HttpURLConnection.java:1965)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling(HttpURLConnection.java:1837)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:185)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.connect(HttpsURLConnectionImpl.java:141)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.openUrl(DownloadCache.java:252)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.downloadAndCache(DownloadCache.java:629)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.openCachedUrl(DownloadCache.java:552)
	at com.android.sdklib.repository.legacy.LegacyDownloader.downloadAndStream(LegacyDownloader.java:82)
	at com.android.repository.impl.downloader.LocalFileAwareDownloader.downloadAndStream(LocalFileAwareDownloader.java:51)
	at com.android.repository.impl.manager.RemoteRepoLoaderImpl.lambda$fetchPackages$0(RemoteRepoLoaderImpl.java:149)
	at java.base/java.util.concurrent.Executors$RunnableAdapter.call(Executors.java:545)
	at java.base/java.util.concurrent.FutureTask.run(FutureTask.java:328)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at java.base/java.lang.Thread.run(Thread.java:1474)

IO exception while downloading manifest:
java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 407 Proxy Authentication Required"
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling0(HttpURLConnection.java:1965)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling(HttpURLConnection.java:1837)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:185)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.connect(HttpsURLConnectionImpl.java:141)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.openUrl(DownloadCache.java:252)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.downloadAndCache(DownloadCache.java:629)
	at com.android.sdklib.repository.legacy.remote.internal.DownloadCache.openCachedUrl(DownloadCache.java:552)
	at com.android.sdklib.repository.legacy.LegacyDownloader.downloadAndStream(LegacyDownloader.java:82)
	at com.android.repository.impl.downloader.LocalFileAwareDownloader.downloadAndStream(LocalFileAwareDownloader.java:51)
	at com.android.repository.impl.manager.RemoteRepoLoaderImpl.lambda$fetchPackages$0(RemoteRepoLoaderImpl.java:149)
	at java.base/java.util.concurrent.Executors$RunnableAdapter.call(Executors.java:545)
	at java.base/java.util.concurrent.FutureTask.run(FutureTask.java:328)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at java.base/java.lang.Thread.run(Thread.java:1474)

Still waiting for package manifests to be fetched remotely.

FAILURE: Build failed with an exception.

* What went wrong:
Could not determine the dependencies of task ':reroll-adapters:input:ui-compose:compileAndroidMain'.
> Failed to find Build Tools revision 36.0.0

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

BUILD FAILED in 2s
10 actionable tasks: 1 executed, 9 up-to-date

<sandbox_violations>
node(16823) deny(1) system-info vfs.disk-space
node(16823) deny(1) system-info vfs.disk-space
node(16823) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16823) deny(1) system-info vfs.disk-space
node(16823) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16823) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16823) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16823) deny(1) system-info vfs.disk-space
node(16823) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16824) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16834) deny(1) sysctl-read kern.iossupportversion
node(16826) deny(1) system-info vfs.disk-space
node(16826) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16822) deny(1) system-info vfs.disk-space
node(16826) deny(1) system-info vfs.disk-space
node(16826) deny(1) system-info vfs.disk-space
node(16826) deny(1) system-info vfs.disk-space
node(16843) deny(1) sysctl-read kern.iossupportversion
node(16844) deny(1) sysctl-read kern.iossupportversion
node(16845) deny(1) sysctl-read kern.iossupportversion
node(16846) deny(1) sysctl-read kern.iossupportversion
node(16847) deny(1) sysctl-read kern.iossupportversion
node(16848) deny(1) sysctl-read kern.iossupportversion
node(16849) deny(1) sysctl-read kern.iossupportversion
node(16850) deny(1) sysctl-read kern.iossupportversion
node(16851) deny(1) sysctl-read kern.iossupportversion
node(16852) deny(1) sysctl-read kern.iossupportversion
node(16855) deny(1) sysctl-read kern.iossupportversion
node(16854) deny(1) sysctl-read kern.iossupportversion
node(16821) deny(1) system-info vfs.disk-space
node(16821) deny(1) system-info vfs.disk-space
node(16821) deny(1) system-info vfs.disk-space
node(16821) deny(1) system-info vfs.disk-space
node(16819) deny(1) system-info vfs.disk-space
node(16865) deny(1) sysctl-read kern.iossupportversion
node(16821) deny(1) system-info vfs.disk-space
node(16821) deny(1) system-info vfs.disk-space
node(16867) deny(1) sysctl-read kern.iossupportversion
node(16870) deny(1) sysctl-read kern.iossupportversion
node(16873) deny(1) sysctl-read kern.iossupportversion
node(16821) deny(1) system-info vfs.disk-space
node(16821) deny(1) system-info vfs.disk-space
node(16821) deny(1) system-info vfs.disk-space
node(16821) deny(1) system-info vfs.disk-space
node(16887) deny(1) sysctl-read kern.iossupportversion
node(16888) deny(1) sysctl-read kern.iossupportversion
node(16890) deny(1) sysctl-read kern.iossupportversion
node(16890) deny(1) system-info vfs.disk-space
node(16890) deny(1) system-info vfs.disk-space
node(16891) deny(1) sysctl-read kern.iossupportversion
node(16904) deny(1) sysctl-read kern.iossupportversion
node(16905) deny(1) sysctl-read kern.iossupportversion
node(16905) deny(1) system-info vfs.disk-space
node(16905) deny(1) system-info vfs.disk-space
node(16819) deny(1) system-info vfs.disk-space
node(16819) deny(1) system-info vfs.disk-space
sh(16909) deny(1) sysctl-read kern.iossupportversion
bash(16909) deny(1) sysctl-read kern.iossupportversion
uname(16912) deny(1) sysctl-read kern.iossupportversion
xargs(16915) deny(1) sysctl-read kern.iossupportversion
sed(16916) deny(1) sysctl-read kern.iossupportversion
echo(16918) deny(1) sysctl-read kern.iossupportversion
echo(16919) deny(1) sysctl-read kern.iossupportversion
java(16909) deny(1) sysctl-read kern.iossupportversion
java(16909) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(16909) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(16909) deny(1) system-info vfs.disk-space
java(16909) deny(1) system-info vfs.disk-space
java(16909) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(16909) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(16909) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(16909) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(16909) deny(1) system-info vfs.disk-space
java(16909) deny(1) system-info vfs.disk-space
java(16909) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(16909) deny(1) system-info vfs.disk-space
java(16909) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 5

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
 played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
Checked 3 plugins: goblin-ambush, haunted-house, srd52
0 issues
4230 not played yet: 4230 pieces of content
Library coverage: no books

> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses
> Task :reroll-tools:architecture:compileTestKotlin
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE

> Task :reroll-adapters:output:dnd-files:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true


> Task :reroll-tools:importer-dnd:test
2026-12-21 11:53:31.955 java[54903:22770466] Connection Invalid error for service com.apple.hiservices-xpcservice.
2026-12-21 11:53:31.955 java[54903:22770440] Error received in message reply handler: Connection invalid
2026-12-21 11:53:31.956 java[54903:22770440] +[NSXPCSharedListener endpointForReply:withListenerName:replyErrorCode:]: an error occurred while attempting to obtain endpoint for listener 'ClientCallsAuxiliary': Connection invalid
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses

> Task :reroll-app:headless:jvmTest

BotProgramTest[jvm] > the program reports the runs on its output as the old bot did and exits with nought()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:41

BotProgramTest[jvm] > the program refuses an option of the D&D bot on its error stream and exits with two()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:53
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true


> Task :reroll-tools:architecture:test
2026-12-21 11:53:34.903 java[54987:22771068] Connection Invalid error for service com.apple.hiservices-xpcservice.
2026-12-21 11:53:34.903 java[54987:22771056] Error received in message reply handler: Connection invalid
2026-12-21 11:53:34.904 java[54987:22771056] +[NSXPCSharedListener endpointForReply:withListenerName:replyErrorCode:]: an error occurred while attempting to obtain endpoint for listener 'ClientCallsAuxiliary': Connection invalid
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:architecture:check

> Task :reroll-adapters:input:ui-compose:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:headless:jvmTest
There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q9rx-7629/kotlin/reroll-app/headless/build/reports/tests/jvmTest/index.html

179 tests completed, 2 failed, 4 skipped

> Task :reroll-app:headless:allTests FAILED
```

## Run 6

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
pileJava NO-SOURCE
> Task :reroll-tools:fidelity:classes UP-TO-DATE
> Task :reroll-tools:importer-dnd:classes UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:fidelity:jar UP-TO-DATE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:importer-dnd:jar UP-TO-DATE
> Task :reroll-app:installed:jvmTest UP-TO-DATE
> Task :reroll-app:installed:allTests UP-TO-DATE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestJava NO-SOURCE
> Task :reroll-tools:fidelity:testClasses UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-tools:fidelity:test UP-TO-DATE
> Task :reroll-tools:fidelity:check UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:notices:compileKotlin UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:notices:compileJava NO-SOURCE
> Task :reroll-tools:notices:classes UP-TO-DATE
> Task :reroll-tools:notices:jar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests
> Task :reroll-adapters:output:dnd-files:check
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE

> Task :reroll-tools:notices:checkNotices
notices: THIRD_PARTY_NOTICES.md is current

> Task :reroll-tools:notices:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileTestJava NO-SOURCE
> Task :reroll-tools:notices:testClasses UP-TO-DATE
> Task :reroll-tools:notices:test UP-TO-DATE
> Task :reroll-tools:notices:check
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
2026-12-21 12:12:32.493 java[71475:22857656] Error received in message reply handler: Connection invalid
2026-12-21 12:12:32.493 java[71475:22857704] Connection Invalid error for service com.apple.hiservices-xpcservice.
2026-12-21 12:12:32.494 java[71475:22857656] +[NSXPCSharedListener endpointForReply:withListenerName:replyErrorCode:]: an error occurred while attempting to obtain endpoint for listener 'ClientCallsAuxiliary': Connection invalid

> Task :reroll-adapters:input:ui-compose:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true


> Task :reroll-app:headless:jvmTest

BotProgramTest[jvm] > the program reports the runs on its output as the old bot did and exits with nought()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:41
2026-12-21 12:12:32.904 java[71472:22857631] Connection Invalid error for service com.apple.hiservices-xpcservice.
2026-12-21 12:12:32.904 java[71472:22857607] Error received in message reply handler: Connection invalid
2026-12-21 12:12:32.905 java[71472:22857607] +[NSXPCSharedListener endpointForReply:withListenerName:replyErrorCode:]: an error occurred while attempting to obtain endpoint for listener 'ClientCallsAuxiliary': Connection invalid
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

BotProgramTest[jvm] > the program refuses an option of the D&D bot on its error stream and exits with two()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:53


> Task :reroll-tools:importer-dnd:test
2026-12-21 12:12:34.091 java[71473:22857628] Error received in message reply handler: Connection invalid
2026-12-21 12:12:34.091 java[71473:22857678] Connection Invalid error for service com.apple.hiservices-xpcservice.
2026-12-21 12:12:34.092 java[71473:22857628] +[NSXPCSharedListener endpointForReply:withListenerName:replyErrorCode:]: an error occurred while attempting to obtain endpoint for listener 'ClientCallsAuxiliary': Connection invalid
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:desktop:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:headless:jvmTest
There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q9rx-7629/kotlin/reroll-app/headless/build/reports/tests/jvmTest/index.html

> Task :reroll-app:headless:allTests FAILED

179 tests completed, 2 failed, 4 skipped
Remove shutdown hook failed
java.lang.IllegalStateException: Shutdown in progress
	at java.base/java.lang.ApplicationShutdownHooks.remove(ApplicationShutdownHooks.java:83)
	at java.base/java.lang.Runtime.removeShutdownHook(Runtime.java:252)
	at org.gradle.process.internal.shutdown.ShutdownHooks.removeShutdownHook(ShutdownHooks.java:38)
	at org.gradle.process.internal.DefaultExecHandle.setEndStateInfo(DefaultExecHandle.java:224)
	at org.gradle.process.internal.DefaultExecHandle.aborted(DefaultExecHandle.java:434)
	at org.gradle.process.internal.ExecHandleRunner.completed(ExecHandleRunner.java:199)
	at org.gradle.process.internal.ExecHandleRunner.lambda$completeProcess$0(ExecHandleRunner.java:153)
	at org.gradle.internal.operations.CurrentBuildOperationRef.with(CurrentBuildOperationRef.java:85)
	at org.gradle.process.internal.ExecHandleRunner.completeProcess(ExecHandleRunner.java:151)
	at java.base/java.util.concurrent.CompletableFuture$UniRun.tryFire(CompletableFuture.java:808)
	at java.base/java.util.concurrent.CompletableFuture.postComplete(CompletableFuture.java:531)
	at java.base/java.util.concurrent.CompletableFuture.complete(CompletableFuture.java:2206)
	at org.gradle.process.internal.streams.OutputStreamsForwarder.streamFinished(OutputStreamsForwarder.java:77)
	at org.gradle.process.internal.streams.ExecOutputHandleRunner.run(ExecOutputHandleRunner.java:65)
	at org.gradle.internal.concurrent.ExecutorPolicy$CatchAndRecordFailures.onExecute(ExecutorPolicy.java:65)
	at org.gradle.internal.concurrent.AbstractManagedExecutor$1.run(AbstractManagedExecutor.java:47)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at java.base/java.lang.Thread.run(Thread.java:1474)
Remove shutdown hook failed
java.lang.IllegalStateException: Shutdown in progress
	at java.base/java.lang.ApplicationShutdownHooks.remove(ApplicationShutdownHooks.java:83)
	at java.base/java.lang.Runtime.removeShutdownHook(Runtime.java:252)
	at org.gradle.process.internal.shutdown.ShutdownHooks.removeShutdownHook(ShutdownHooks.java:38)
	at org.gradle.process.internal.DefaultExecHandle.setEndStateInfo(DefaultExecHandle.java:224)
	at org.gradle.process.internal.DefaultExecHandle.aborted(DefaultExecHandle.java:434)
	at org.gradle.process.internal.ExecHandleRunner.completed(ExecHandleRunner.java:199)
	at org.gradle.process.internal.ExecHandleRunner.lambda$completeProcess$0(ExecHandleRunner.java:153)
	at org.gradle.internal.operations.CurrentBuildOperationRef.with(CurrentBuildOperationRef.java:85)
	at org.gradle.process.internal.ExecHandleRunner.completeProcess(ExecHandleRunner.java:151)
	at java.base/java.util.concurrent.CompletableFuture$UniRun.tryFire(CompletableFuture.java:808)
	at java.base/java.util.concurrent.CompletableFuture.postComplete(CompletableFuture.java:531)
	at java.base/java.util.concurrent.CompletableFuture.complete(CompletableFuture.java:2206)
	at org.gradle.process.internal.streams.OutputStreamsForwarder.streamFinished(OutputStreamsForwarder.java:77)
	at org.gradle.process.internal.streams.ExecOutputHandleRunner.run(ExecOutputHandleRunner.java:65)
	at org.gradle.internal.concurrent.ExecutorPolicy$CatchAndRecordFailures.onExecute(ExecutorPolicy.java:65)
	at org.gradle.internal.concurrent.AbstractManagedExecutor$1.run(AbstractManagedExecutor.java:47)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at java.base/java.lang.Thread.run(Thread.java:1474)
Remove shutdown hook failed
java.lang.IllegalStateException: Shutdown in progress
	at java.base/java.lang.ApplicationShutdownHooks.remove(ApplicationShutdownHooks.java:83)
	at java.base/java.lang.Runtime.removeShutdownHook(Runtime.java:252)
	at org.gradle.process.internal.shutdown.ShutdownHooks.removeShutdownHook(ShutdownHooks.java:38)
	at org.gradle.process.internal.DefaultExecHandle.setEndStateInfo(DefaultExecHandle.java:224)
	at org.gradle.process.internal.DefaultExecHandle.aborted(DefaultExecHandle.java:434)
	at org.gradle.process.internal.ExecHandleRunner.completed(ExecHandleRunner.java:199)
	at org.gradle.process.internal.ExecHandleRunner.lambda$completeProcess$0(ExecHandleRunner.java:153)
	at org.gradle.internal.operations.CurrentBuildOperationRef.with(CurrentBuildOperationRef.java:85)
	at org.gradle.process.internal.ExecHandleRunner.completeProcess(ExecHandleRunner.java:151)
	at java.base/java.util.concurrent.CompletableFuture$UniRun.tryFire(CompletableFuture.java:808)
	at java.base/java.util.concurrent.CompletableFuture.postComplete(CompletableFuture.java:531)
	at java.base/java.util.concurrent.CompletableFuture.complete(CompletableFuture.java:2206)
	at org.gradle.process.internal.streams.OutputStreamsForwarder.streamFinished(OutputStreamsForwarder.java:77)
	at org.gradle.process.internal.streams.ExecOutputHandleRunner.run(ExecOutputHandleRunner.java:65)
	at org.gradle.internal.concurrent.ExecutorPolicy$CatchAndRecordFailures.onExecute(ExecutorPolicy.java:65)
	at org.gradle.internal.concurrent.AbstractManagedExecutor$1.run(AbstractManagedExecutor.java:47)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at java.base/java.lang.Thread.run(Thread.java:1474)

> Task :reroll-adapters:input:ui-compose:jvmTest

Gradle Test Run :reroll-adapters:input:ui-compose:jvmTest[jvm] FAILED
    org.gradle.process.ProcessExecutionException at DefaultExecHandle.java:485

> Task :reroll-tools:importer-dnd:test

Gradle Test Run :reroll-tools:importer-dnd:test FAILED
    org.gradle.process.ProcessExecutionException at DefaultExecHandle.java:485

> Task :reroll-app:desktop:jvmTest

Gradle Test Run :reroll-app:desktop:jvmTest[jvm] FAILED
    org.gradle.process.ProcessExecutionException at DefaultExecHandle.java:485

The message received from the daemon indicates that the daemon has disappeared.
Build request sent: Build{id=05d5e241-0762-4163-9043-fa4930256f17, currentDir=/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q9rx-7629}
Attempting to read last messages from the daemon log...
Daemon pid: 74087
  log file: /Users/yonatankarp-rudin/.sdlcopilot/check-home/.gradle/daemon/9.9.4/daemon-74087.out.log
----- Last 20 lines from daemon log file - daemon-74087.out.log -----
	at org.gradle.process.internal.ExecHandleRunner.completed(ExecHandleRunner.java:199)
	at org.gradle.process.internal.ExecHandleRunner.lambda$completeProcess$0(ExecHandleRunner.java:153)
	at org.gradle.internal.operations.CurrentBuildOperationRef.with(CurrentBuildOperationRef.java:85)
	at org.gradle.process.internal.ExecHandleRunner.completeProcess(ExecHandleRunner.java:151)
	at java.base/java.util.concurrent.CompletableFuture$UniRun.tryFire(CompletableFuture.java:808)
	at java.base/java.util.concurrent.CompletableFuture.postComplete(CompletableFuture.java:531)
	at java.base/java.util.concurrent.CompletableFuture.complete(CompletableFuture.java:2206)
	at org.gradle.process.internal.streams.OutputStreamsForwarder.streamFinished(OutputStreamsForwarder.java:77)
	at org.gradle.process.internal.streams.ExecOutputHandleRunner.run(ExecOutputHandleRunner.java:65)
	at org.gradle.internal.concurrent.ExecutorPolicy$CatchAndRecordFailures.onExecute(ExecutorPolicy.java:65)
	at org.gradle.internal.concurrent.AbstractManagedExecutor$1.run(AbstractManagedExecutor.java:47)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1090)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:614)
	at java.base/java.lang.Thread.run(Thread.java:1474)

Gradle Test Run :reroll-tools:importer-dnd:test FAILED
    org.gradle.process.ProcessExecutionException at DefaultExecHandle.java:485

Gradle Test Run :reroll-app:desktop:jvmTest[jvm] FAILED
    org.gradle.process.ProcessExecutionException at DefaultExecHandle.java:485----- End of the daemon log -----


FAILURE: Build failed with an exception.

* What went wrong:
Gradle build daemon disappeared unexpectedly (it may have been killed or may have crashed)

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.
```

## Run 7

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
2] plugins/rules/srd52/spells/core.yaml: 320.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area.moves: moves is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
4230 not played yet: 4230 pieces of content
Library coverage: no books

> Task :reroll-tools:architecture:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:headless:compileTestKotlinJvm
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses
> Task :reroll-tools:architecture:check

> Task :reroll-app:headless:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:headless:allTests
> Task :reroll-app:headless:check
```

## Run 8

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
ndition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.targeting.area.shape: cone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.resolution.effects.0: randomAction is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.rolled: rolled is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area.moves: moves is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
4230 not played yet: 4230 pieces of content
Library coverage: no books

> Task :reroll-adapters:input:ui-compose:allTests
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check

BUILD SUCCESSFUL in 7m 30s
182 actionable tasks: 36 executed, 146 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 9

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
es/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
4230 not played yet: 4230 pieces of content
Library coverage: no books

> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses
> Task :reroll-tools:importer-dnd:compileTestKotlin
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE

> Task :reroll-app:headless:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses
> Task :reroll-tools:architecture:compileTestKotlin
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE

> Task :reroll-tools:importer-dnd:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:importer-dnd:check

> Task :reroll-adapters:output:dnd-files:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-plugins:dnd:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses
> Task :reroll-adapters:output:github-releases:allTests
> Task :reroll-adapters:output:github-releases:check

> Task :reroll-tools:architecture:test

ArchitectureRulesTest > the main code and the build files break no architecture rule() FAILED
    org.opentest4j.AssertionFailedError at ArchitectureRulesTest.kt:23
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses

> Task :reroll-adapters:input:ui-compose:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:architecture:test FAILED

140 tests completed, 1 failed

> Task :reroll-plugins:dnd:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':reroll-tools:architecture:test'.
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q9rx-7629/kotlin/reroll-tools/architecture/build/reports/tests/test/index.html

* Try:
> Run with --scan to get full insights from a Build Scan (powered by Develocity).

BUILD FAILED in 9m 40s
177 actionable tasks: 121 executed, 56 up-to-date
```

## Run 10

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
/srd52/spells/core.yaml: 320.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area.moves: moves is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
Checked 3 plugins: goblin-ambush, haunted-house, srd52
0 issues
4230 not played yet: 4230 pieces of content
Library coverage: no books

> Task :reroll-tools:cli:compileKotlin
> Task :reroll-tools:cli:compileJava NO-SOURCE
> Task :reroll-tools:cli:classes UP-TO-DATE
> Task :reroll-tools:cli:jar UP-TO-DATE
> Task :reroll-tools:cli:compileTestKotlin FROM-CACHE
> Task :reroll-tools:cli:compileTestJava NO-SOURCE
> Task :reroll-tools:cli:testClasses UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin FROM-CACHE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-tools:cli:test UP-TO-DATE
> Task :reroll-tools:cli:check UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin FROM-CACHE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE

BUILD SUCCESSFUL in 15s
182 actionable tasks: 30 executed, 51 from cache, 101 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 11

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
ml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
4230 not played yet: 4230 pieces of content
Library coverage: no books

> Task :reroll-tools:cli:compileKotlin
> Task :reroll-tools:cli:compileJava NO-SOURCE
> Task :reroll-tools:cli:classes UP-TO-DATE
> Task :reroll-tools:cli:jar UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin FROM-CACHE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin FROM-CACHE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-tools:cli:compileTestKotlin
> Task :reroll-tools:cli:compileTestJava NO-SOURCE
> Task :reroll-tools:cli:testClasses UP-TO-DATE
> Task :reroll-tools:cli:test UP-TO-DATE
> Task :reroll-tools:cli:check UP-TO-DATE

> Task :reroll-tools:architecture:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:architecture:check

BUILD SUCCESSFUL in 23s
182 actionable tasks: 32 executed, 27 from cache, 123 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 12

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
n is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 318.activation.resolution.effects.5: removeCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.targeting.area.shape: cone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.resolution.effects.0: randomAction is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.rolled: rolled is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area.moves: moves is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
Checked 3 plugins: goblin-ambush, haunted-house, srd52
0 issues
4230 not played yet: 4230 pieces of content
Library coverage: no books

BUILD SUCCESSFUL in 14s
182 actionable tasks: 29 executed, 153 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 13

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
8.activation.resolution.effects.4: removeCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 318.activation.resolution.effects.5: removeCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.targeting.area.shape: cone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.resolution.effects.0: randomAction is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.rolled: rolled is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area.moves: moves is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
4230 not played yet: 4230 pieces of content
Library coverage: no books

BUILD SUCCESSFUL in 15s
182 actionable tasks: 29 executed, 52 from cache, 101 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 14

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
0.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
4230 not played yet: 4230 pieces of content
Library coverage: no books
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet

> Task :reroll-tools:cli:compileKotlin
> Task :reroll-tools:cli:compileJava NO-SOURCE
> Task :reroll-tools:cli:classes UP-TO-DATE
> Task :reroll-tools:cli:jar UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin FROM-CACHE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin FROM-CACHE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-tools:cli:compileTestKotlin
> Task :reroll-tools:cli:compileTestJava NO-SOURCE
> Task :reroll-tools:cli:testClasses UP-TO-DATE
> Task :reroll-tools:cli:test UP-TO-DATE
> Task :reroll-tools:cli:check UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE

BUILD SUCCESSFUL in 20s
182 actionable tasks: 32 executed, 49 from cache, 101 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 15

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
s/core.yaml: 318.activation.resolution.effects.4: removeCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 318.activation.resolution.effects.5: removeCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.targeting.area.shape: cone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.resolution.effects.0: randomAction is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.rolled: rolled is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area.moves: moves is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] pl4230 not played yet: 4230 pieces of content
Library coverage: no books
ugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet

BUILD SUCCESSFUL in 11s
182 actionable tasks: 29 executed, 153 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 16

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
.yaml: 320.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area.moves: moves is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
0 issues
4230 not played yet: 4230 pieces of content
Library coverage: no books
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet

> Task :reroll-tools:cli:compileKotlin
> Task :reroll-tools:cli:compileJava NO-SOURCE
> Task :reroll-tools:cli:classes UP-TO-DATE
> Task :reroll-tools:cli:jar UP-TO-DATE
> Task :reroll-tools:cli:compileTestKotlin
> Task :reroll-tools:cli:compileTestJava NO-SOURCE
> Task :reroll-tools:cli:testClasses UP-TO-DATE
> Task :reroll-tools:cli:test UP-TO-DATE
> Task :reroll-tools:cli:check UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE

BUILD SUCCESSFUL in 20s
182 actionable tasks: 33 executed, 48 from cache, 101 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 17

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
s/core.yaml: 318.activation.resolution.effects.4: removeCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 318.activation.resolution.effects.5: removeCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.targeting.area.shape: cone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.activation.resolution.effects.0: randomAction is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 319.rolled: rolled is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.activation.area.moves: moves is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 320.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.resolution.effects.1: ordeal is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 321.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
4230 not played yet: 4230 pieces of content
Library coverage: no books

BUILD SUCCESSFUL in 10s
182 actionable tasks: 29 executed, 153 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## CI only

Steps CI runs that the lab's checks can't:

- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (ubuntu-latest); push to main, pull request, manual): different OS, Linux matrix entry; checks run on macOS
- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (windows-latest); push to main, pull request, manual): different OS, Windows matrix entry
- `npm run test:coverage` (ci.yml / coverage; push to main, pull request, manual): different OS, pinned to ubuntu-latest
- `cargo clippy --locked --all-targets -- -D warnings && cargo test --locked` (ci.yml / tauri (macos-latest); push to main, pull request, manual): network, fetches crates from crates.io / static.crates.io, not reachable
- `npm run notices -- --check, npm run ui:build, cargo clippy, cargo test` (ci.yml / tauri (ubuntu-latest, windows-latest); push to main, pull request, manual): different OS, Linux and Windows matrix entries
- `npm run test:ui -- --project=chromium|webkit` (ci.yml / ui (chromium, webkit); push to main, pull request, manual): different OS, pinned to ubuntu-latest; Playwright browsers download from hosts not allowed
- `npm run test:soak && npm run bot:check` (ci.yml / nightly; nightly schedule, manual (nightly input)): different OS, pinned to ubuntu-latest, scheduled
- `npx tauri build --debug` (ci.yml / bundle (ubuntu-latest, windows-latest, macos-latest); weekly schedule, manual (bundle input)): network, needs crates.io; Linux/Windows entries are also other OSes
- `signed Tauri release build and upload` (release.yml / all jobs; push of v* tag): needs secrets, uses Apple and Windows signing secrets
