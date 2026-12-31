---
description: Verify ARVEX Android build, tests, and lint with the approved JDK and SDK environment.
agent: arvex-qa-reviewer
subagent: true
---
Verify the requested ARVEX change: $ARGUMENTS

If no verification scope is supplied, first check whether Android build inputs changed. If they
are unchanged, report the existing inherited Android evidence clearly instead of rerunning it.
Otherwise run the fresh combined suite from `Android/` with `JAVA_HOME="$HOME/.jdks/temurin-25"`
and `ANDROID_HOME="$HOME/Android/Sdk"` (`ANDROID_SDK_ROOT="$ANDROID_HOME"`):

`./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --rerun-tasks`

Use normal permission-checked tools; shell commands may require approval. Do not modify source,
tests, Gradle files, dependencies, manifests, or permissions to make checks pass. Report exact
working directory, environment, exit status, build time/tasks, test counts and failures/errors/
skips, lint error/warning counts, APK path/size, and warnings. Mark connected/device/emulator/
browser checks unavailable unless they actually ran. Do not commit, stage, push, or print secrets.
