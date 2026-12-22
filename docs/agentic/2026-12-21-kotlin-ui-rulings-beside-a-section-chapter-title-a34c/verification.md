# Verification: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-21 10:07:18 UTC | full check | build | timed out | - | 900.0s |
| 2 | 2026-12-21 10:19:41 UTC | full check | after fix 1 | failed | 1 | 610.2s |
| 3 | 2026-12-21 10:29:02 UTC | full check | after fix 2 | failed | 1 | 557.6s |
| 4 | 2026-12-21 10:52:03 UTC | full check | after fix 3 | failed | 1 | 1.0s |
| 5 | 2026-12-21 10:52:05 UTC | full check | after fix 3 | failed | 1 | 1.1s |
| 6 | 2026-12-21 11:11:25 UTC | full check | after fix 3 | failed | 1 | 0.8s |
| 7 | 2026-12-21 12:23:58 UTC | full check | after fix 3 | timed out | - | 1800.0s |
| 8 | 2026-12-21 13:03:29 UTC | full check | after fix 3 | failed | 1 | 573.4s |
| 9 | 2026-12-21 14:53:52 UTC | full check | build | passed | 0 | 47.2s |
| 10 | 2026-12-21 15:42:49 UTC | full check | build | passed | 0 | 53.7s |
| 11 | 2026-12-21 18:36:11 UTC | full check | build | passed | 0 | 70.4s |
| 12 | 2026-12-21 18:53:56 UTC | full check | build | passed | 0 | 66.6s |
| 13 | 2026-12-21 19:08:25 UTC | full check | build | passed | 0 | 54.3s |
| 14 | 2026-12-21 22:33:18 UTC | full check | build | passed | 0 | 427.5s |
| 15 | 2026-12-21 23:10:41 UTC | full check | build | passed | 0 | 506.9s |

## Run 1

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
l-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses
> Task :reroll-fixtures:system-d6-files:jvmJar

> Task :reroll-adapters:input:ui-compose:compileKotlinJvm
e: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/BottomBar.kt:68:9 No value passed for parameter 'onClick'.
e: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/BottomBar.kt:68:87 Inapplicable candidate(s): fun close(): Unit
e: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/BottomBar.kt:71:34 No value passed for parameter 'onClick'.
e: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/BottomBar.kt:71:99 Inapplicable candidate(s): fun showMap(): Unit
e: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/BottomBar.kt:72:9 No value passed for parameter 'onClick'.
e: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/BottomBar.kt:72:88 Inapplicable candidate(s): fun toggleMore(): Unit

> Task :reroll-adapters:input:ui-compose:compileKotlinJvm FAILED
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses
> Task :reroll-plugins:dnd:jvmJar
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses

> Task :reroll-fixtures:system-d6-files:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:dnd-view:compileKotlinJvm
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses
> Task :reroll-adapters:output:dnd-view:jvmJar

> Task :reroll-adapters:output:content-yaml:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-fixtures:system-d6-files:allTests
> Task :reroll-fixtures:system-d6-files:check
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses
> Task :reroll-adapters:output:content-yaml:allTests
> Task :reroll-adapters:output:content-yaml:check
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses
> Task :reroll-adapters:output:dnd-files:jvmJar

> Task :reroll-adapters:output:dnd-view:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:installed:compileKotlinJvm
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses
> Task :reroll-app:installed:jvmJar
> Task :reroll-tools:notices:compileKotlin
> Task :reroll-tools:notices:compileJava NO-SOURCE
> Task :reroll-tools:notices:classes UP-TO-DATE
> Task :reroll-tools:notices:jar
> Task :reroll-app:installed:compileTestKotlinJvm
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses
> Task :reroll-tools:fidelity:compileKotlin
> Task :reroll-tools:fidelity:compileJava NO-SOURCE
> Task :reroll-tools:fidelity:classes UP-TO-DATE
> Task :reroll-tools:fidelity:jar
> Task :reroll-app:headless:compileKotlinJvm
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses
> Task :reroll-app:headless:jvmJar
> Task :reroll-adapters:output:dnd-view:allTests
> Task :reroll-adapters:output:dnd-view:check
> Task :reroll-tools:fidelity:compileTestKotlin
> Task :reroll-tools:fidelity:compileTestJava NO-SOURCE
> Task :reroll-tools:fidelity:testClasses

> Task :reroll-tools:notices:checkNotices
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
notices: THIRD_PARTY_NOTICES.md is current

> Task :reroll-tools:notices:compileTestKotlin
> Task :reroll-tools:notices:compileTestJava NO-SOURCE
> Task :reroll-tools:notices:testClasses

> Task :reroll-app:installed:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:fidelity:test

> Task :reroll-tools:fidelity:check
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:notices:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:notices:check
> Task :reroll-app:installed:allTests
> Task :reroll-app:installed:check
> Task :reroll-app:headless:compileTestKotlinJvm
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses
> Task :reroll-tools:importer-dnd:compileKotlin
> Task :reroll-tools:importer-dnd:compileJava NO-SOURCE
> Task :reroll-tools:importer-dnd:classes UP-TO-DATE
> Task :reroll-tools:importer-dnd:jar

> Task :reroll-app:headless:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:importer-dnd:compileTestKotlin
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses

> Task :reroll-tools:importer-dnd:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true


> Task :reroll-app:headless:jvmTest

BotProgramTest[jvm] > the program reports the runs on its output as the old bot did and exits with nought()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:41

BotProgramTest[jvm] > the program refuses an option of the D&D bot on its error stream and exits with two()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:53
2026-12-21 10:55:17.524 java[99748:21386562] Connection Invalid error for service com.apple.hiservices-xpcservice.
2026-12-21 10:55:17.524 java[99748:21386536] Error received in message reply handler: Connection invalid
2026-12-21 10:55:17.525 java[99748:21386536] +[NSXPCSharedListener endpointForReply:withListenerName:replyErrorCode:]: an error occurred while attempting to obtain endpoint for listener 'ClientCallsAuxiliary': Connection invalid

> Task :reroll-plugins:dnd:compileTestKotlinJvm
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses

> Task :reroll-adapters:output:dnd-files:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:github-releases:allTests
> Task :reroll-adapters:output:github-releases:check

> Task :reroll-plugins:dnd:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-plugins:dnd:allTests
> Task :reroll-plugins:dnd:check

> Task :reroll-app:headless:jvmTest

179 tests completed, 2 failed, 4 skipped
There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-app/headless/build/reports/tests/jvmTest/index.html

> Task :reroll-app:headless:allTests FAILED
> Task :reroll-adapters:output:dnd-files:allTests
> Task :reroll-adapters:output:dnd-files:check

<sandbox_violations>
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(99905) deny(1) system-info vfs.disk-space
java(19225) deny(1) system-info vfs.disk-space
java(19225) deny(1) system-info vfs.disk-space
java(19225) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 2

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
l-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-app:installed:jvmTest UP-TO-DATE
> Task :reroll-app:installed:allTests UP-TO-DATE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-tools:notices:compileKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileJava NO-SOURCE
> Task :reroll-tools:notices:classes UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-tools:fidelity:compileKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileJava NO-SOURCE
> Task :reroll-tools:importer-dnd:classes UP-TO-DATE
> Task :reroll-tools:importer-dnd:jar UP-TO-DATE
> Task :reroll-tools:fidelity:compileJava NO-SOURCE
> Task :reroll-tools:fidelity:classes UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-tools:fidelity:jar UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-tools:notices:jar UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestJava NO-SOURCE
> Task :reroll-tools:fidelity:testClasses UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:fidelity:test UP-TO-DATE
> Task :reroll-tools:fidelity:check UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE

> Task :reroll-tools:notices:checkNotices
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
notices: THIRD_PARTY_NOTICES.md is current

> Task :reroll-tools:notices:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileTestJava NO-SOURCE
> Task :reroll-tools:notices:testClasses UP-TO-DATE
> Task :reroll-tools:notices:test UP-TO-DATE
> Task :reroll-tools:notices:check
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE

> Task :reroll-tools:importer:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:importer:check

> Task :reroll-tools:importer-dnd:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:importer-dnd:check

> Task :reroll-app:headless:jvmTest

BotProgramTest[jvm] > the program reports the runs on its output as the old bot did and exits with nought()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:41

BotProgramTest[jvm] > the program refuses an option of the D&D bot on its error stream and exits with two()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:53
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:input:ui-compose:compileKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses
> Task :reroll-app:desktop:jvmJar
> Task :reroll-app:desktop:compileTestKotlinJvm
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses
> Task :reroll-tools:architecture:compileKotlin
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar
> Task :reroll-tools:architecture:compileTestKotlin
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE

> Task :reroll-app:desktop:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses

> Task :reroll-tools:architecture:test

ArchitectureRulesTest > the main code and the build files break no architecture rule() FAILED
    org.opentest4j.AssertionFailedError at ArchitectureRulesTest.kt:23
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

GeneratedDocsTest > the committed diagrams and package graph are what the code generates() FAILED
    org.opentest4j.AssertionFailedError at GeneratedDocsTest.kt:24

140 tests completed, 2 failed
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:architecture:test FAILED

> Task :reroll-adapters:input:ui-compose:jvmTest

> Task :reroll-app:desktop:allTests
> Task :reroll-app:desktop:check

> Task :reroll-app:headless:jvmTest
There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-app/headless/build/reports/tests/jvmTest/index.html

179 tests completed, 2 failed, 4 skipped

> Task :reroll-app:headless:allTests FAILED

> Task :reroll-adapters:input:ui-compose:jvmTest

BottomBarTest[jvm] > with the party's drawer open party is the place selected()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:64

BottomBarTest[jvm] > with more open more is the place selected()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:77

BottomBarTest[jvm] > with nothing open over the page story is the place selected()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:51

FocusTest[jvm] > on a phone the journal's sheet, drawn apart from the frame, takes the bar's keys, ctrl with j putting it away()[jvm] FAILED
    java.util.concurrent.TimeoutException at ArrayList.java:1596

FocusTest[jvm] > on the game screen the keyboard steps from the page to each choice, then the bar's vitals, rest, party, journal, save and menu()[jvm] FAILED
    org.opentest4j.AssertionFailedError at FocusTest.kt:209

1903 tests completed, 5 failed
There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/build/reports/tests/jvmTest/index.html

> Task :reroll-adapters:input:ui-compose:allTests FAILED
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

FAILURE: Build completed with 3 failures.

1: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-tools:architecture:test'.
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-tools/architecture/build/reports/tests/test/index.html

* Try:
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
==============================================================================

2: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-app:headless:allTests' (registered by plugin 'reroll.kotlin-multiplatform').
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-app/headless/build/reports/tests/allTests/index.html

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.
==============================================================================

3: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-adapters:input:ui-compose:allTests' (registered by plugin 'reroll.kotlin-multiplatform').
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/build/reports/tests/allTests/index.html

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.
==============================================================================

BUILD FAILED in 10m 9s
177 actionable tasks: 45 executed, 9 from cache, 123 up-to-date

<sandbox_violations>
bash(63383) deny(1) sysctl-read kern.iossupportversion
sh(63387) deny(1) sysctl-read kern.iossupportversion
bash(63387) deny(1) sysctl-read kern.iossupportversion
uname(63390) deny(1) sysctl-read kern.iossupportversion
sed(63394) deny(1) sysctl-read kern.iossupportversion
xargs(63393) deny(1) sysctl-read kern.iossupportversion
echo(63397) deny(1) sysctl-read kern.iossupportversion
echo(63398) deny(1) sysctl-read kern.iossupportversion
java(63387) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(63387) deny(1) system-info vfs.disk-space
java(63387) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(63387) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(63387) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(63387) deny(1) system-info vfs.disk-space
java(63387) deny(1) system-info vfs.disk-space
java(63387) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(63387) deny(1) system-info vfs.disk-space
java(63387) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 3

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
lackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileKotlin UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:notices:compileJava NO-SOURCE
> Task :reroll-tools:fidelity:compileKotlin UP-TO-DATE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:fidelity:compileJava NO-SOURCE
> Task :reroll-tools:notices:classes UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileJava NO-SOURCE
> Task :reroll-tools:importer-dnd:classes UP-TO-DATE
> Task :reroll-tools:notices:jar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-tools:fidelity:classes UP-TO-DATE
> Task :reroll-app:installed:jvmTest UP-TO-DATE
> Task :reroll-app:installed:allTests UP-TO-DATE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-tools:fidelity:jar UP-TO-DATE
> Task :reroll-tools:importer-dnd:jar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestKotlin UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-tools:fidelity:compileTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-tools:fidelity:testClasses UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-tools:importer-dnd:test UP-TO-DATE
> Task :reroll-tools:fidelity:test UP-TO-DATE
> Task :reroll-tools:fidelity:check UP-TO-DATE
> Task :reroll-tools:importer-dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE

> Task :reroll-tools:notices:checkNotices
notices: THIRD_PARTY_NOTICES.md is current
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:notices:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileTestJava NO-SOURCE
> Task :reroll-tools:notices:testClasses UP-TO-DATE
> Task :reroll-tools:notices:test UP-TO-DATE
> Task :reroll-tools:notices:check

> Task :reroll-app:headless:jvmTest

BotProgramTest[jvm] > the program reports the runs on its output as the old bot did and exits with nought()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:41

BotProgramTest[jvm] > the program refuses an option of the D&D bot on its error stream and exits with two()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BotProgramTest.kt:53
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:architecture:test FAILED

ArchitectureRulesTest > the main code and the build files break no architecture rule() FAILED
    org.opentest4j.AssertionFailedError at ArchitectureRulesTest.kt:23

GeneratedDocsTest > the committed diagrams and package graph are what the code generates() FAILED
    org.opentest4j.AssertionFailedError at GeneratedDocsTest.kt:24

> Task :reroll-adapters:input:ui-compose:jvmTest

BottomBarTest[jvm] > with the party's drawer open party is the place selected()[jvm] FAILED
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

140 tests completed, 2 failed
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:64

BottomBarTest[jvm] > with more open more is the place selected()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:77

BottomBarTest[jvm] > with nothing open over the page story is the place selected()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:51

FocusTest[jvm] > on a phone the journal's sheet, drawn apart from the frame, takes the bar's keys, ctrl with j putting it away()[jvm] FAILED
    java.util.concurrent.TimeoutException at ArrayList.java:1596

FocusTest[jvm] > on the game screen the keyboard steps from the page to each choice, then the bar's vitals, rest, party, journal, save and menu()[jvm] FAILED
    org.opentest4j.AssertionFailedError at FocusTest.kt:209

> Task :reroll-app:headless:jvmTest

179 tests completed, 2 failed, 4 skipped
There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-app/headless/build/reports/tests/jvmTest/index.html

> Task :reroll-app:headless:allTests FAILED

> Task :reroll-adapters:input:ui-compose:jvmTest

1903 tests completed, 5 failed
There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/build/reports/tests/jvmTest/index.html

> Task :reroll-adapters:input:ui-compose:allTests FAILED
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

FAILURE: Build completed with 3 failures.

1: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-tools:architecture:test'.
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-tools/architecture/build/reports/tests/test/index.html

* Try:
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
==============================================================================

2: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-app:headless:allTests' (registered by plugin 'reroll.kotlin-multiplatform').
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-app/headless/build/reports/tests/allTests/index.html

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.
==============================================================================

3: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-adapters:input:ui-compose:allTests' (registered by plugin 'reroll.kotlin-multiplatform').
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/build/reports/tests/allTests/index.html

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.
==============================================================================

BUILD FAILED in 9m 17s
177 actionable tasks: 33 executed, 144 up-to-date
```

## Run 4

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

FAILURE: Build failed with an exception.

* What went wrong:
Directory '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin' does not contain a Gradle build.

A Gradle build's root directory should contain one of the possible settings files: settings.gradle, settings.gradle.kts, settings.gradle.dcl. It may also contain one of the possible build files: build.gradle, build.gradle.kts, build.gradle.dcl.

To create a new Gradle build in this directory run 'gradlew init'

For more information about the 'init' task, please refer to https://docs.gradle.org/9.9.4/userguide/build_init_plugin.html in the Gradle documentation.

For more details on creating a Gradle build, please refer to https://docs.gradle.org/9.9.4/userguide/tutorial_using_tasks.html in the Gradle documentation.

* Try:
> Run gradlew init to create a new Gradle build in this directory.
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Get more help at https://help.gradle.org.

BUILD FAILED in 754ms
```

## Run 5

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

FAILURE: Build failed with an exception.

* What went wrong:
Directory '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin' does not contain a Gradle build.

A Gradle build's root directory should contain one of the possible settings files: settings.gradle, settings.gradle.kts, settings.gradle.dcl. It may also contain one of the possible build files: build.gradle, build.gradle.kts, build.gradle.dcl.

To create a new Gradle build in this directory run 'gradlew init'

For more information about the 'init' task, please refer to https://docs.gradle.org/9.9.4/userguide/build_init_plugin.html in the Gradle documentation.

For more details on creating a Gradle build, please refer to https://docs.gradle.org/9.9.4/userguide/tutorial_using_tasks.html in the Gradle documentation.

* Try:
> Run gradlew init to create a new Gradle build in this directory.
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Get more help at https://help.gradle.org.

BUILD FAILED in 710ms
```

## Run 6

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

FAILURE: Build failed with an exception.

* What went wrong:
Directory '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin' does not contain a Gradle build.

A Gradle build's root directory should contain one of the possible settings files: settings.gradle, settings.gradle.kts, settings.gradle.dcl. It may also contain one of the possible build files: build.gradle, build.gradle.kts, build.gradle.dcl.

To create a new Gradle build in this directory run 'gradlew init'

For more information about the 'init' task, please refer to https://docs.gradle.org/9.9.4/userguide/build_init_plugin.html in the Gradle documentation.

For more details on creating a Gradle build, please refer to https://docs.gradle.org/9.9.4/userguide/tutorial_using_tasks.html in the Gradle documentation.

* Try:
> Run gradlew init to create a new Gradle build in this directory.
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Get more help at https://help.gradle.org.

BUILD FAILED in 466ms
```

## Run 7

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-tools:importer:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:importer:compileTestJava NO-SOURCE
> Task :reroll-tools:importer:testClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:importer:test UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-tools:importer:check UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:fidelity:compileKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileKotlin UP-TO-DATE
> Task :reroll-tools:fidelity:compileJava NO-SOURCE
> Task :reroll-tools:fidelity:classes UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileJava NO-SOURCE
> Task :reroll-tools:importer-dnd:classes UP-TO-DATE
> Task :reroll-app:installed:jvmTest UP-TO-DATE
> Task :reroll-tools:fidelity:jar UP-TO-DATE
> Task :reroll-tools:importer-dnd:jar UP-TO-DATE
> Task :reroll-app:installed:allTests UP-TO-DATE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestJava NO-SOURCE
> Task :reroll-tools:fidelity:testClasses UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-tools:notices:compileKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileJava NO-SOURCE
> Task :reroll-tools:notices:classes UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:notices:jar UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-tools:fidelity:test UP-TO-DATE
> Task :reroll-tools:fidelity:check UP-TO-DATE
> Task :reroll-tools:importer-dnd:test UP-TO-DATE
> Task :reroll-tools:importer-dnd:check UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE

> Task :reroll-tools:notices:checkNotices
notices: THIRD_PARTY_NOTICES.md is current

> Task :reroll-tools:notices:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileTestJava NO-SOURCE
> Task :reroll-tools:notices:testClasses UP-TO-DATE
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
> Task :reroll-tools:notices:test UP-TO-DATE
> Task :reroll-tools:notices:check
2026-12-21 12:54:15.215 java[16074:23201030] Connection Invalid error for service com.apple.hiservices-xpcservice.
2026-12-21 12:54:15.215 java[16074:23201011] Error received in message reply handler: Connection invalid
2026-12-21 12:54:15.216 java[16074:23201011] +[NSXPCSharedListener endpointForReply:withListenerName:replyErrorCode:]: an error occurred while attempting to obtain endpoint for listener 'ClientCallsAuxiliary': Connection invalid

> Task :reroll-adapters:input:ui-compose:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:headless:compileTestKotlinJvm
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses

> Task :reroll-tools:architecture:test

ArchitectureRulesTest > the main code and the build files break no architecture rule() FAILED
    org.opentest4j.AssertionFailedError at ArchitectureRulesTest.kt:23
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

GeneratedDocsTest > the committed diagrams and package graph are what the code generates() FAILED
    org.opentest4j.AssertionFailedError at GeneratedDocsTest.kt:24

140 tests completed, 2 failed

> Task :reroll-tools:architecture:test FAILED

> Task :reroll-app:headless:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:headless:allTests
> Task :reroll-app:headless:check
```

## Run 8

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
plication:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-tools:importer:compileTestKotlin UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-tools:importer:compileTestJava NO-SOURCE
> Task :reroll-tools:importer:testClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:importer:test UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-tools:importer:check UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-tools:notices:compileKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileJava NO-SOURCE
> Task :reroll-tools:notices:classes UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-tools:notices:jar UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:allTests UP-TO-DATE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileJava NO-SOURCE
> Task :reroll-tools:importer-dnd:classes UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:importer-dnd:jar UP-TO-DATE
> Task :reroll-tools:fidelity:compileKotlin UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:fidelity:compileJava NO-SOURCE
> Task :reroll-tools:fidelity:classes UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-tools:fidelity:jar UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:importer-dnd:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-tools:importer-dnd:test UP-TO-DATE
> Task :reroll-tools:importer-dnd:check UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestJava NO-SOURCE
> Task :reroll-tools:fidelity:testClasses UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:fidelity:test UP-TO-DATE
> Task :reroll-tools:fidelity:check UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE

> Task :reroll-tools:notices:checkNotices
notices: THIRD_PARTY_NOTICES.md is current

> Task :reroll-tools:notices:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:notices:compileTestJava NO-SOURCE
> Task :reroll-tools:notices:testClasses UP-TO-DATE
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
> Task :reroll-tools:notices:test UP-TO-DATE
> Task :reroll-tools:notices:check

> Task :reroll-app:headless:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:architecture:test FAILED

ArchitectureRulesTest > the main code and the build files break no architecture rule() FAILED
    org.opentest4j.AssertionFailedError at ArchitectureRulesTest.kt:23

GeneratedDocsTest > the committed diagrams and package graph are what the code generates() FAILED
    org.opentest4j.AssertionFailedError at GeneratedDocsTest.kt:24
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

140 tests completed, 2 failed
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:input:ui-compose:jvmTest

> Task :reroll-app:headless:allTests
> Task :reroll-app:headless:check

> Task :reroll-adapters:input:ui-compose:jvmTest

BottomBarTest[jvm] > with the party's drawer open party is the place selected()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:64

BottomBarTest[jvm] > with more open more is the place selected()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:77

BottomBarTest[jvm] > with nothing open over the page story is the place selected()[jvm] FAILED
    org.opentest4j.AssertionFailedError at BottomBarTest.kt:51

FocusTest[jvm] > on a phone the journal's sheet, drawn apart from the frame, takes the bar's keys, ctrl with j putting it away()[jvm] FAILED
    java.util.concurrent.TimeoutException at ArrayList.java:1596

FocusTest[jvm] > on the game screen the keyboard steps from the page to each choice, then the bar's vitals, rest, party, journal, save and menu()[jvm] FAILED
    org.opentest4j.AssertionFailedError at FocusTest.kt:209

1903 tests completed, 5 failed
There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/build/reports/tests/jvmTest/index.html

> Task :reroll-adapters:input:ui-compose:allTests FAILED
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
177 actionable tasks: 33 executed, 144 up-to-date

FAILURE: Build completed with 2 failures.

1: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-tools:architecture:test'.
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-tools/architecture/build/reports/tests/test/index.html

* Try:
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
==============================================================================

2: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-adapters:input:ui-compose:allTests' (registered by plugin 'reroll.kotlin-multiplatform').
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin/reroll-adapters/input/ui-compose/build/reports/tests/allTests/index.html

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.
==============================================================================

BUILD FAILED in 9m 33s
```

## Run 9

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
l: 323.components: components is not played yet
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
4230 not played yet: 4230 pieces of content
Library coverage: no books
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

BUILD SUCCESSFUL in 9s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin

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

> Task :verifyTestCounts
::notice title=Test count:::reroll-adapters:output:dnd-view ran 310 tests, more than 10% above floor 281; raise the floor
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1903 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 385 | 375 | ok |
| :reroll-adapters:output:dnd-files | 924 | 906 | ok |
| :reroll-adapters:output:dnd-view | 310 | 281 | raise floor |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 76 | 73 | ok |
| :reroll-app:headless | 175 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 422 | 420 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4899 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 114 | 114 | ok |
| :reroll-tools:importer-dnd | 197 | 197 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 6s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 10

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
l: 323.components: components is not played yet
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

BUILD SUCCESSFUL in 8s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin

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

> Task :verifyTestCounts
::notice title=Test count:::reroll-adapters:output:dnd-view ran 310 tests, more than 10% above floor 281; raise the floor
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1922 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 386 | 375 | ok |
| :reroll-adapters:output:dnd-files | 924 | 906 | ok |
| :reroll-adapters:output:dnd-view | 310 | 281 | raise floor |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 77 | 73 | ok |
| :reroll-app:headless | 175 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 426 | 420 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4899 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 114 | 114 | ok |
| :reroll-tools:importer-dnd | 197 | 197 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 6s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 11

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
les/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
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

BUILD SUCCESSFUL in 20s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE

> Task :build-logic:extractPrecompiledScriptPluginPlugins UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin
> Task :build-logic:compilePluginsBlocks UP-TO-DATE
> Task :build-logic:generatePrecompiledScriptPluginAccessors UP-TO-DATE
> Task :build-logic:generateScriptPluginAdapters UP-TO-DATE
> Task :build-logic:compileKotlin UP-TO-DATE
> Task :build-logic:compileJava NO-SOURCE
> Task :build-logic:pluginDescriptors UP-TO-DATE
> Task :build-logic:processResources UP-TO-DATE
> Task :build-logic:classes UP-TO-DATE
> Task :build-logic:jar UP-TO-DATE

> Task :verifyTestCounts
::notice title=Test count:::reroll-adapters:output:dnd-view ran 310 tests, more than 10% above floor 281; raise the floor
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1933 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 386 | 375 | ok |
| :reroll-adapters:output:dnd-files | 924 | 906 | ok |
| :reroll-adapters:output:dnd-view | 310 | 281 | raise floor |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 80 | 73 | ok |
| :reroll-app:headless | 175 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 426 | 420 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4899 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 114 | 114 | ok |
| :reroll-tools:importer-dnd | 197 | 197 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 11s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 12

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
: 323.components: components is not played yet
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
4230 not played yet: 4230 pieces of content
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
Library coverage: no books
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

BUILD SUCCESSFUL in 19s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin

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

> Task :verifyTestCounts
::notice title=Test count:::reroll-adapters:output:dnd-view ran 310 tests, more than 10% above floor 281; raise the floor
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1936 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 386 | 375 | ok |
| :reroll-adapters:output:dnd-files | 924 | 906 | ok |
| :reroll-adapters:output:dnd-view | 310 | 281 | raise floor |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 80 | 73 | ok |
| :reroll-app:headless | 175 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 426 | 420 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4899 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 114 | 114 | ok |
| :reroll-tools:importer-dnd | 197 | 197 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 9s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 13

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
: 323.components: components is not played yet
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
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin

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

> Task :verifyTestCounts
::notice title=Test count:::reroll-adapters:output:dnd-view ran 310 tests, more than 10% above floor 281; raise the floor
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1938 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 386 | 375 | ok |
| :reroll-adapters:output:dnd-files | 924 | 906 | ok |
| :reroll-adapters:output:dnd-view | 310 | 281 | raise floor |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 80 | 73 | ok |
| :reroll-app:headless | 175 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 426 | 420 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4899 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 114 | 114 | ok |
| :reroll-tools:importer-dnd | 197 | 197 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 6s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 14

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
l: 323.components: components is not played yet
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
4230 not played yet: 4230 pieces of content
Library coverage: no books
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

BUILD SUCCESSFUL in 9s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE

> Task :build-logic:extractPrecompiledScriptPluginPlugins UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin
> Task :build-logic:compilePluginsBlocks UP-TO-DATE
> Task :build-logic:generatePrecompiledScriptPluginAccessors UP-TO-DATE
> Task :build-logic:generateScriptPluginAdapters UP-TO-DATE
> Task :build-logic:compileKotlin UP-TO-DATE
> Task :build-logic:compileJava NO-SOURCE
> Task :build-logic:pluginDescriptors UP-TO-DATE
> Task :build-logic:processResources UP-TO-DATE
> Task :build-logic:classes UP-TO-DATE
> Task :build-logic:jar UP-TO-DATE

> Task :verifyTestCounts
::notice title=Test count:::reroll-adapters:output:dnd-view ran 310 tests, more than 10% above floor 281; raise the floor
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1938 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 386 | 375 | ok |
| :reroll-adapters:output:dnd-files | 924 | 906 | ok |
| :reroll-adapters:output:dnd-view | 310 | 281 | raise floor |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 80 | 73 | ok |
| :reroll-app:headless | 175 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 426 | 420 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4899 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 114 | 114 | ok |
| :reroll-tools:importer-dnd | 197 | 197 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 7s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 15

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
 played yet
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
4211 not played yet: 4211 pieces of content
Library coverage: no books

BUILD SUCCESSFUL in 18s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2pl66-a34c/kotlin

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

> Task :verifyTestCounts
::notice title=Test count:::reroll-adapters:output:dnd-files ran 1054 tests, more than 10% above floor 906; raise the floor
::notice title=Test count:::reroll-adapters:output:dnd-view ran 310 tests, more than 10% above floor 281; raise the floor
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 78 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1938 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 395 | 375 | ok |
| :reroll-adapters:output:dnd-files | 1054 | 906 | raise floor |
| :reroll-adapters:output:dnd-view | 310 | 281 | raise floor |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 80 | 73 | ok |
| :reroll-app:headless | 180 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 426 | 420 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4958 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:cli | 19 | 19 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 119 | 119 | ok |
| :reroll-tools:importer-dnd | 356 | 356 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 19s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## CI only

Steps CI runs that the lab's checks can't:

- `npm run typecheck, lint, format:check, check-pack:fixtures, npm test` (ci.yml / check (ubuntu-latest, windows-latest, macos-latest); pull request, push to main, manual): other, TypeScript job; this ticket changes only Kotlin (TS changes are banned), and Node 26 lives under the real HOME's nvm, which the empty-HOME sandbox lacks
- `./gradlew check -Proborazzi.test.verify=true (with Android compile), checkPack, verifyTestCounts` (ci.yml / kotlin (ubuntu-latest); pull request, push to main, manual): different OS, Picture baselines are made and verified on Linux only, with the runner's Android SDK
- `./gradlew check, checkPack, verifyTestCounts` (ci.yml / kotlin (windows-latest); pull request, push to main, manual): different OS, Windows runner
- `./gradlew :reroll-app:headless:soak` (ci.yml / nightly; nightly, manual): different OS, ubuntu-latest only, long soak
- `Installer builds and signed latest.json` (kotlin-release.yml (macos-latest, macos-15-intel, windows-latest, ubuntu-22.04); tag, manual via ci.yml installers): needs secrets, Signing keys and the release environment; other OSes
