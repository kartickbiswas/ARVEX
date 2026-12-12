# ADR 0001 — Repository Layout and Agent Configuration

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** ARVEX project owner (direction), environment setup task

## Context

The Android Studio project already existed at `D:\ARVEX\Android`. The project needed a
repository-level structure for documentation, artwork, agent instructions, and shared skills
without moving or recreating the Android project.

## Decision

1. Keep the Android Studio project in `Android/`; do not move it to the repository root.
2. Place product/engineering documentation in `Docs/`, with decision records in
   `Docs/decisions/`.
3. Keep brand assets in `Icons/` and approved UI references in `UI Reference Images/`.
4. Store canonical agent instructions in `.pi/APPEND_SYSTEM.md`.
5. Load those instructions in the active agent through `opencode.json` (`instructions`), and keep
   `AGENTS.md` as a short entry point.
6. Store shared skills in `.agents/skills/`, which the active agent discovers automatically.
7. Do not initialize Git or commit automatically during setup; recommend it to the owner.

## Consequences

- The Android project remains untouched and buildable with its existing Gradle configuration.
- Documentation and skills live outside the Android build, so they do not affect the APK.
- `.pi/APPEND_SYSTEM.md` is the single source of project rules; `AGENTS.md` must not duplicate
  them.
- Git initialization and the first commit remain an explicit owner action.
