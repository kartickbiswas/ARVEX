# Security Review — GH-C.1.4 Launcher Closure

## Summary

This review covered the final public history and Android launcher replacement at
`c92da3b4d12bce5a1e831c45f00bd0537b09fd53`.

| # | Severity | File | Lines | Vulnerability | Confidence |
|---|----------|------|-------|---------------|------------|
| 1 | 🔴 CRITICAL | Docs/ARVEX-Artwork-Licensing.md | 51-53 | Launcher and AI-generated brand rights are not fully cleared for publication | 10/10 |
| 2 | 🟠 HIGH | Android/app/build/outputs/apk/ | ignored build output | Ignored APK output exists in the local checkout but is absent from Git | 9/10 |
| 3 | 🟡 MEDIUM | .git/info/refs | stale advertising file | Stale public ref advertisement metadata was present | 9/10 |
| 4 | 🟡 MEDIUM | Android build | exact public HEAD build | Build readiness must be demonstrated against the exact public HEAD | 9/10 |

## Findings

1. **Launcher rights are unresolved.**
   `Docs/ARVEX-Artwork-Licensing.md` and `THIRD_PARTY_NOTICES.md` document owner-confirmed
   AI-generated provenance but explicitly do not establish exclusive copyright ownership or
   trademark clearance. The generator identity and terms were not supplied, so service-specific
   usage terms remain unverified. This is a rights clearance blocker; it is not evidence of
   infringement.

2. **Build artifacts remain locally ignored.**
   Debug and unsigned release APK files exist under ignored `Android/app/build/` output. The
   public Git history contains no APK or AAB path. The working directory must not be distributed
   as a source archive with build outputs unless they are intentionally included.

3. **Stale ref metadata was corrected.**
   `.git/info/refs` and stale `packed-refs` entries once advertised old public refs. Effective
   refs were already only `master` and `HEAD`. The stale metadata was removed and packed refs
   refreshed. The local public repository now advertises only
   `c92da3b4d12bce5a1e831c45f00bd0537b09fd53` as `refs/heads/master`.

4. **Exact public build is now verified.**
   The public checkout at `c92da3b4d12bce5a1e831c45f00bd0537b09fd53` completed debug assembly,
   unsigned release assembly, JVM tests, AndroidTest Kotlin compilation, and debug/release lint
   with no failures. There were 413 JVM tests across 39 classes, 0 failures, 0 errors, and 0
   skipped tests. Debug lint and release lint each reported 20 warnings and zero errors.

## Verification limits

- No physical Android device or OEM launcher was available. Mask and theme behavior cannot be
  claimed from this host verification.
- No exploit or secret was found by the reachable-history audit, but the scan cannot prove
  absence of every undisclosed secret format.
- The launcher-rights finding is a publication blocker until owner-approved rights evidence or
  replacement artwork is available.
- GitHub publication was not authorized or performed.
