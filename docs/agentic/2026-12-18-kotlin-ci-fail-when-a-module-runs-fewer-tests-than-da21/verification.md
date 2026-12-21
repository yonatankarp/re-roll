# Verification: Kotlin CI: fail when a module runs fewer tests than expected

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-19 08:50:33 UTC | item 1 | build | failed | 1 | 0.4s |
| 2 | 2026-12-19 11:45:52 UTC | item 1 | build | failed | 1 | 13.7s |
| 3 | 2026-12-19 11:52:55 UTC | full check | build | failed | 1 | 65.0s |
| 4 | 2026-12-19 12:28:12 UTC | full check | build | failed | 1 | 7.4s |
| 5 | 2026-12-19 12:32:42 UTC | full check | build | passed | 0 | 51.4s |
| 6 | 2026-12-19 17:37:59 UTC | full check | build | passed | 0 | 8.9s |
| 7 | 2026-12-19 22:54:57 UTC | full check | build | passed | 0 | 11.9s |
| 8 | 2026-12-19 23:18:58 UTC | full check | build | passed | 0 | 9.0s |
| 9 | 2026-12-19 23:24:24 UTC | full check | build | passed | 0 | 8.4s |
| 10 | 2026-12-19 23:25:20 UTC | full check | build | passed | 0 | 7.2s |
| 11 | 2026-12-20 00:18:20 UTC | full check | build | passed | 0 | 8.4s |
| 12 | 2026-12-20 00:20:24 UTC | full check | build | passed | 0 | 7.4s |
| 13 | 2026-12-20 00:21:37 UTC | full check | build | passed | 0 | 7.3s |

## Run 1

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
Fetching distribution.
Downloading https://services.gradle.org/distributions/gradle-9.8.0-bin.zip

Attempt 1/1 failed. Reason: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 403 host is not on the allow list"
Exception in thread "main" java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 403 host is not on the allow list"
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling0(HttpURLConnection.java:1965)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling(HttpURLConnection.java:1837)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:185)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream0(HttpURLConnection.java:1377)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream(HttpURLConnection.java:1302)
	at java.base/java.net.HttpURLConnection.getResponseCode(HttpURLConnection.java:493)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.getResponseCode(HttpsURLConnectionImpl.java:307)
	at org.gradle.wrapper.Download.download(SourceFile:1)
	at org.gradle.wrapper.Install.forceFetch(SourceFile)
	at org.gradle.wrapper.Install.lambda$createDist$0(SourceFile:9)
	at org.gradle.wrapper.Install.createDist(SourceFile:24)
	at org.gradle.wrapper.GradleWrapperMain.lambda$prepareWrapper$0(SourceFile:2)
	at org.gradle.wrapper.GradleWrapperMain.main(SourceFile:2)

<sandbox_violations>
bash(76503) deny(1) sysctl-read kern.iossupportversion
grep(76507) deny(1) sysctl-read kern.iossupportversion
head(76508) deny(1) sysctl-read kern.iossupportversion
git(76506) deny(1) sysctl-read kern.iossupportversion
git(76506) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
git(76506) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
dirname(76509) deny(1) sysctl-read kern.iossupportversion
sh(76510) deny(1) sysctl-read kern.iossupportversion
bash(76510) deny(1) sysctl-read kern.iossupportversion
uname(76512) deny(1) sysctl-read kern.iossupportversion
xargs(76515) deny(1) sysctl-read kern.iossupportversion
sed(76516) deny(1) sysctl-read kern.iossupportversion
tr(76517) deny(1) sysctl-read kern.iossupportversion
echo(76518) deny(1) sysctl-read kern.iossupportversion
echo(76519) deny(1) sysctl-read kern.iossupportversion
java(76510) deny(1) sysctl-read kern.iossupportversion
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) network-outbound
</sandbox_violations>
```

## Run 2

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
Fetching distribution.
Downloading https://services.gradle.org/distributions/gradle-9.8.0-bin.zip
..............10%..............20%...............30%..............40%...............50%..............60%...............70%..............80%...............90%..............100%

Welcome to Gradle 9.8.0!

Here are the highlights of this release:
 - Java 27 support
 - Maven mirror settings reuse
 - Linked problem locations in build output

For more details see https://docs.gradle.org/9.8.0/release-notes.html

To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 

FAILURE: Build failed with an exception.

* Where:
Build file '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build.gradle.kts' line: 1

* What went wrong:
Error resolving plugin [id: 'org.jetbrains.kotlin.multiplatform', version: '2.5.0', apply: false]
> A problem occurred configuring project ':build-logic'.
   > Could not resolve all artifacts for configuration 'classpath'.
      > Could not resolve org.gradle.kotlin:gradle-kotlin-dsl-plugins:6.7.6.
        Required by:
            buildscript of project ':build-logic' > org.gradle.kotlin.kotlin-dsl:org.gradle.kotlin.kotlin-dsl.gradle.plugin:6.7.6
         > Could not resolve org.gradle.kotlin:gradle-kotlin-dsl-plugins:6.7.6.
            > Could not get resource 'https://plugins.gradle.org/m2/org/gradle/kotlin/gradle-kotlin-dsl-plugins/6.7.6/gradle-kotlin-dsl-plugins-6.7.6.pom'.
               > Could not GET 'https://plugins-artifacts.gradle.org/org.gradle.kotlin/gradle-kotlin-dsl-plugins/6.7.6/7e0193fdeb5c5d9261fe31d877b4955ddcd86039a5f04466386c9befe063b8f1/gradle-kotlin-dsl-plugins-6.7.6.pom'.
                  > Received status code 403 from server: host is not on the allow list

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

BUILD FAILED in 13s

<sandbox_violations>
bash(61037) deny(1) sysctl-read kern.iossupportversion
grep(61042) deny(1) sysctl-read kern.iossupportversion
head(61043) deny(1) sysctl-read kern.iossupportversion
git(61041) deny(1) sysctl-read kern.iossupportversion
git(61041) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
git(61041) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
dirname(61044) deny(1) sysctl-read kern.iossupportversion
sh(61045) deny(1) sysctl-read kern.iossupportversion
bash(61045) deny(1) sysctl-read kern.iossupportversion
uname(61047) deny(1) sysctl-read kern.iossupportversion
xargs(61050) deny(1) sysctl-read kern.iossupportversion
sed(61051) deny(1) sysctl-read kern.iossupportversion
tr(61052) deny(1) sysctl-read kern.iossupportversion
echo(61053) deny(1) sysctl-read kern.iossupportversion
echo(61054) deny(1) sysctl-read kern.iossupportversion
java(61045) deny(1) sysctl-read kern.iossupportversion
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) network-outbound
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
jspawnhelper(61168) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(61168) deny(1) system-info vfs.disk-space
chmod(61168) deny(1) sysctl-read kern.iossupportversion
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
jspawnhelper(61169) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) sysctl-read kern.iossupportversion
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(61169) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(61169) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(61169) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) network-outbound
java(61169) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 3

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin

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

> Configure project :reroll-app:desktop
w: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/reroll-app/desktop/build.gradle.kts:24:44: 'val currentOs: String' is deprecated. currentOs is deprecated and will be removed in a future release. You might need to replace currentOs with these explicit dependencies:
implementation("org.jetbrains.compose.ui:ui:<composeVersion>")
implementation("org.jetbrains.compose.foundation:foundation:<composeVersion>")
implementation("org.jetbrains.compose.material:material:<composeVersion>")
Compose now publishes an artifact containing binaries for all supported desktop operating systems. During packaging, binaries for non-target operating systems are automatically removed.

> Configure project :reroll-adapters:input:ui-compose
w: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/reroll-adapters/input/ui-compose/build.gradle.kts:49:44: 'val currentOs: String' is deprecated. currentOs is deprecated and will be removed in a future release. You might need to replace currentOs with these explicit dependencies:
implementation("org.jetbrains.compose.ui:ui:<composeVersion>")
implementation("org.jetbrains.compose.foundation:foundation:<composeVersion>")
implementation("org.jetbrains.compose.material:material:<composeVersion>")
Compose now publishes an artifact containing binaries for all supported desktop operating systems. During packaging, binaries for non-target operating systems are automatically removed.

[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

FAILURE: Build failed with an exception.

* What went wrong:
Could not determine the dependencies of task ':reroll-adapters:input:ui-compose:compileAndroidMain'.
> SDK location not found. Define a valid SDK location with an ANDROID_HOME environment variable or by setting the sdk.dir path in your project's local properties file at '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/local.properties'.

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD FAILED in 1m 4s
9 actionable tasks: 9 up-to-date

<sandbox_violations>
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) network-outbound
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) file-read-data /Users/yonatankarp-rudin/.sdlcopilot/worktrees
java(65075) deny(1) file-read-data /Users/yonatankarp-rudin
java(65075) deny(1) mach-lookup com.apple.FSEvents
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
jspawnhelper(65230) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) sysctl-read kern.iossupportversion
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) mach-lookup com.apple.CoreServices.coreservicesd
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) mach-lookup com.apple.DiskArbitration.diskarbitrationd
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) mach-lookup com.apple.DiskArbitration.diskarbitrationd
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Java/JavaVirtualMachines
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java_home(65230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java_home(65230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
jspawnhelper(65231) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) sysctl-read kern.iossupportversion
java(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(65231) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(65231) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(65231) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(65075) deny(1) system-info vfs.disk-space
jspawnhelper(65232) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) sysctl-read kern.iossupportversion
java(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(65232) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(65232) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(65232) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(65075) deny(1) system-info vfs.disk-space
jspawnhelper(65233) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) sysctl-read kern.iossupportversion
java(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(65233) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(65233) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(65233) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 4

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin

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
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:blackbox:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:headless:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:blackbox:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:headless:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:input:bot:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:input:bot:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:blackbox:jvmProcessResources NO-SOURCE
> Task :reroll-app:headless:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6-files:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:blackbox:processJvmMainResources SKIPPED
> Task :reroll-app:headless:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-domain:run:jvmTestProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmTestProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmTestResources SKIPPED
> Task :reroll-app:headless:jvmTestProcessResources NO-SOURCE
> Task :reroll-domain:story:processJvmTestResources SKIPPED
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-app:headless:processJvmTestResources SKIPPED
> Task :reroll-fixtures:system-d6-files:jvmTestProcessResources NO-SOURCE
> Task :reroll-tools:architecture:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:input:bot:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmTestProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6-files:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:jvmTestProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmTestResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:blackbox:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:input:bot:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:processJvmTestResources SKIPPED
> Task :reroll-tools:architecture:processResources NO-SOURCE
> Task :reroll-adapters:input:blackbox:processJvmTestResources SKIPPED
> Task :reroll-fixtures:test-kit:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:bot:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:save:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :reroll-tools:architecture:moduleEdges UP-TO-DATE
> Task :reroll-tools:architecture:processTestResources NO-SOURCE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :third-party:concentus:compileTestJava NO-SOURCE
> Task :third-party:concentus:processTestResources NO-SOURCE
> Task :third-party:concentus:testClasses UP-TO-DATE
> Task :third-party:concentus:test NO-SOURCE
> Task :third-party:concentus:check UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm FAILED
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility

[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':reroll-domain:kernel:compileKotlinJvm' (registered by plugin 'reroll.kotlin-multiplatform').
> Could not resolve all files for configuration ':reroll-domain:kernel:jvmCompileClasspath'.
   > Could not resolve org.jetbrains.kotlin:kotlin-stdlib:2.5.0.
     Required by:
         project ':reroll-domain:kernel'
      > Could not resolve org.jetbrains.kotlin:kotlin-stdlib:2.5.0.
         > Could not get resource 'https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/2.5.0/kotlin-stdlib-2.5.0.pom'.
            > Could not GET 'https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/2.5.0/kotlin-stdlib-2.5.0.pom'.
               > Received status code 403 from server: host is not on the allow list
      > Could not resolve org.jetbrains.kotlin:kotlin-stdlib:2.5.0.
         > Could not get resource 'https://dl.google.com/dl/android/maven2/org/jetbrains/kotlin/kotlin-stdlib/2.5.0/kotlin-stdlib-2.5.0.pom'.
            > Could not GET 'https://dl.google.com/dl/android/maven2/org/jetbrains/kotlin/kotlin-stdlib/2.5.0/kotlin-stdlib-2.5.0.pom'.
               > Received status code 403 from server: host is not on the allow list

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD FAILED in 7s
35 actionable tasks: 22 executed, 13 up-to-date

<sandbox_violations>
java(69940) deny(1) sysctl-read kern.iossupportversion
java(69940) deny(1) system-info vfs.disk-space
java(69940) deny(1) system-info vfs.disk-space
java(69940) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(69940) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(69940) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(69940) deny(1) system-info vfs.disk-space
java(69940) deny(1) system-info vfs.disk-space
java(69940) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(69814) deny(1) system-info vfs.disk-space
jspawnhelper(69941) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(69941) deny(1) system-info vfs.disk-space
java(69941) deny(1) sysctl-read kern.iossupportversion
java(69941) deny(1) system-info vfs.disk-space
java(69941) deny(1) system-info vfs.disk-space
java(69941) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(69941) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(69941) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(69941) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(69941) deny(1) system-info vfs.disk-space
java(69941) deny(1) system-info vfs.disk-space
java(69941) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(69814) deny(1) system-info vfs.disk-space
jspawnhelper(69942) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(69942) deny(1) system-info vfs.disk-space
java(69942) deny(1) sysctl-read kern.iossupportversion
java(69942) deny(1) system-info vfs.disk-space
java(69942) deny(1) system-info vfs.disk-space
java(69942) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(69942) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(69942) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(69942) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(69942) deny(1) system-info vfs.disk-space
java(69942) deny(1) system-info vfs.disk-space
java(69942) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(69814) deny(1) system-info vfs.disk-space
java(69814) deny(1) system-info vfs.disk-space
java(69814) deny(1) system-info vfs.disk-space
java(69814) deny(1) system-info vfs.disk-space
java(69814) deny(1) system-info vfs.disk-space
java(69814) deny(1) network-outbound
java(69814) deny(1) system-info vfs.disk-space
java(69814) deny(1) system-info vfs.disk-space
java(69814) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 5

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
poseResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmMainClasses
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-fixtures:system-d6:compileKotlinJvm
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileTestKotlinJvm
> Task :reroll-fixtures:system-d6:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmTestClasses
> Task :reroll-fixtures:system-d6:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6:check UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-domain:kernel:compileTestKotlinJvm
> Task :reroll-domain:kernel:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:kernel:jvmTestClasses
> Task :reroll-domain:kernel:jvmTest UP-TO-DATE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-domain:story:compileTestKotlinJvm
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmMainClasses
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm
> Task :reroll-app:headless:compileTestKotlinJvm
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses
> Task :reroll-tools:architecture:compileKotlin
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 326 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 115 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 51s
157 actionable tasks: 69 executed, 88 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```

## Run 6

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
ain UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmTest UP-TO-DATE
> Task :reroll-domain:kernel:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-fixtures:system-d6:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6:check UP-TO-DATE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 326 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 115 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 8s
157 actionable tasks: 27 executed, 130 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```

## Run 7

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-fixtures:system-d6:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6:check UP-TO-DATE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check UP-TO-DATE

> Task :reroll-tools:architecture:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:architecture:check

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 324 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 11s
157 actionable tasks: 28 executed, 129 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```

## Run 8

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
RCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:kernel:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 324 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 8s
157 actionable tasks: 27 executed, 130 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```

## Run 9

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
-DATE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 324 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 8s
157 actionable tasks: 27 executed, 130 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```

## Run 10

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
d6:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6:check UP-TO-DATE
> Task :reroll-domain:kernel:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 324 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 7s
157 actionable tasks: 27 executed, 130 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```

## Run 11

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
ain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6:check UP-TO-DATE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 324 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 8s
157 actionable tasks: 27 executed, 130 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```

## Run 12

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
ses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:jvmTest UP-TO-DATE
> Task :reroll-domain:kernel:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6:check UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 324 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 7s
157 actionable tasks: 27 executed, 130 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```

## Run 13

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
ses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6:check UP-TO-DATE
> Task :reroll-domain:kernel:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:allTests UP-TO-DATE
> Task :reroll-domain:kernel:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-domain:story:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-domain:story:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-domain:story:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :reroll-domain:story:jvmTest UP-TO-DATE
> Task :reroll-domain:story:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:check UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:port:compileJvmTestJava NO-SOURCE
> Task :reroll-application:port:jvmTestClasses UP-TO-DATE
> Task :reroll-application:port:jvmTest NO-SOURCE
> Task :reroll-application:port:allTests NO-SOURCE
> Task :reroll-application:port:check UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileTestKotlinJvm NO-SOURCE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmTest NO-SOURCE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:allTests NO-SOURCE
> Task :reroll-fixtures:test-kit:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:bot:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:allTests UP-TO-DATE
> Task :reroll-adapters:output:github-releases:check UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:bot:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:allTests UP-TO-DATE
> Task :reroll-adapters:input:bot:check UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:output:save:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save:allTests UP-TO-DATE
> Task :reroll-adapters:output:save:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:blackbox:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:blackbox:allTests UP-TO-DATE
> Task :reroll-adapters:input:blackbox:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:allTests UP-TO-DATE
> Task :reroll-application:usecase:check UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:allTests UP-TO-DATE
> Task :reroll-adapters:output:save-json:check UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:jvmTest UP-TO-DATE
> Task :reroll-domain:run:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:allTests UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:check UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:allTests UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:check UP-TO-DATE
> Task :reroll-domain:run:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-domain:run:allTests UP-TO-DATE
> Task :reroll-domain:run:check UP-TO-DATE
> Task :reroll-app:installed:compileTestKotlinJvm NO-SOURCE
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:jvmTest NO-SOURCE
> Task :reroll-app:installed:allTests NO-SOURCE
> Task :reroll-app:installed:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-app:headless:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses UP-TO-DATE
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-app:headless:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:allTests UP-TO-DATE
> Task :reroll-app:desktop:check
> Task :reroll-tools:architecture:compileTestKotlin UP-TO-DATE
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileAndroidMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (Mac OS X)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 74 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1899 | 1899 | ok |
| :reroll-adapters:output:content-yaml | 326 | 324 | ok |
| :reroll-adapters:output:dnd-files | 619 | 619 | ok |
| :reroll-adapters:output:dnd-view | 281 | 281 | ok |
| :reroll-adapters:output:github-releases | 37 | 37 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 73 | 73 | ok |
| :reroll-app:headless | 173 | 173 | ok |
| :reroll-application:usecase | 420 | 420 | ok |
| :reroll-domain:kernel | 250 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 4226 | 4226 | ok |
| :reroll-tools:architecture | 136 | 136 | ok |


[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD SUCCESSFUL in 7s
157 actionable tasks: 27 executed, 130 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.8.0/userguide/configuration_cache_enabling.html
```
