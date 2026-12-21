#!/bin/sh
# Usage: gradle-slot.sh <worktree> <gradle args...>
# Runs Gradle in <worktree>'s kotlin/ under one of two machine-wide build slots (mkdir locks), so at most two
# builds run at once across agents and worktrees. A slot whose owner process is gone is reclaimed.
# Wrap a run in `gtimeout 30m` (coreutils) and run it in the foreground.
WT="$1"; shift
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
L="${REROLL_GRADLE_LOCKS:-$HOME/.cache/re-roll-gradle-locks}"; mkdir -p "$L"
while :; do
  for s in 1 2; do
    o=$(cat "$L/slot$s/owner" 2>/dev/null); p=${o%% *}
    if [ -d "$L/slot$s" ] && [ -n "$p" ] && ! kill -0 "$p" 2>/dev/null; then rm -rf "$L/slot$s"; fi
    if mkdir "$L/slot$s" 2>/dev/null; then
      echo "$$ $WT" > "$L/slot$s/owner"
      trap 'rm -rf "$L/slot'$s'"' EXIT INT TERM
      cd "$WT" && nice -n 15 ./kotlin/gradlew -p kotlin -Pkotlin.compiler.execution.strategy=in-process -Dorg.gradle.jvmargs=-Xmx6g "$@"; rc=$?
      exit $rc
    fi
  done
  sleep 5
done
