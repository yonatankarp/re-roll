# Verification: Kotlin CI: fail when a module runs fewer tests than expected

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-19 08:50:33 UTC | item 1 | build | failed | 1 | 0.4s |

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
