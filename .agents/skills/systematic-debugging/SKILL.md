---
name: Systematic Debugging
description: Diagnose ARVEX defects with evidence instead of guesses; covers reproduction, logcat, Gradle diagnostics, Compose inspection, and regression prevention.
---

# Systematic Debugging

## Method

1. **Reproduce** reliably. Record exact steps, device/API level, orientation, and build variant.
2. **Observe** before changing code: read the full stack trace, logcat, and failing test output.
3. **Narrow** the fault to a layer (UI, ViewModel, repository, platform API, build config) using
   evidence.
4. **Hypothesize** one cause at a time and design a check that can falsify it.
5. **Fix** the root cause, not the symptom. Add a regression test where practical.
6. **Verify** with the same reproduction and report the result.

Never "fix" by catching and swallowing exceptions, loosening tests, or disabling lint rules.
Never claim a fix works without running the reproduction.

## Android diagnostics

```bash
adb logcat -d -v time *:E
adb shell dumpsys activity activities
adb shell dumpsys package com.arvex.gaming
./gradlew :app:assembleDebug --stacktrace --info
```

On Windows, use `gradlew.bat` with the same task names.

- Build failures: read the first error, not the last; run with `--stacktrace` only when needed.
- Compose issues: use Layout Inspector, recomposition counts, and `Modifier.testTag`.
- Lifecycle/state bugs: verify `ViewModel` ownership, `SavedStateHandle`, and process death.
- Permission bugs: check `checkSelfPermission`, manifest declaration, and user denial state.
- Performance bugs: measure with Macrobenchmark/Perfetto before and after; report actual numbers.
- Vendor quirks: confirm on a second device or API level before assuming a platform bug.

## Reporting

State what was observed, what was changed, what was verified, and what remains uncertain.
Distinguish "fixed and verified" from "change applied, not yet reproduced".
