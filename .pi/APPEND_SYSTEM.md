# ARVEX — Permanent Project Instructions

These instructions apply to every task in this repository. Read them before planning or editing.
They are loaded by the active coding agent and are the canonical source for project-wide rules.

## Project identity

- Product: **ARVEX — Beyond Gaming**.
- Platform: **Android** (native application).
- Primary technology: **Kotlin + Jetpack Compose + Material 3**, based on the verified
  project baseline (`com.arvex.gaming`, AGP 9.5.3, Kotlin 2.2.10, Gradle 9.6.0).
- Target: broad Android smartphone compatibility. The verified `minSdk` is 29.
- The Android Studio project lives in `Android/`. Do not move, recreate, or restructure it
  without explicit approval.

## Approved navigation destinations

The product has exactly five top-level destinations. Do not add, rename, or remove them
without approval:

1. Home
2. Game Space
3. Portal
4. Store
5. Tools

On compact widths, Game Space uses the short navigation label **Games**; the destination title
remains **Game Space**.

Mandatory V1 modules: **Game Space**, **Performance Center**, **Gaming Bar**. They live under
Tools with contextual entry points; they are not top-level tabs.

Home has a header and five content areas, in this order: **Featured banner**, **Recently Played**,
**Installed Games**, **Performance Overview**, **Suggested Games**. The featured banner is a
fixed-height editorial carousel from a bundled local catalog: manual swipe only, no automatic
rotation, no advertisements or sponsored placement, hidden when no valid item exists (ADR 0010).
There is no Discover section.

## Approved architecture and design direction

- Keep a single Gradle module (`:app`) initially. Organize code by feature with clear package
  boundaries; extract Gradle modules only when justified.
- Use manual dependency injection with an `AppContainer`. Do not add Hilt/Koin without approval.
- Use official Android navigation APIs. The exact library and version must be verified before a
  dependency is added; do not build a custom back stack.
- Use DataStore for application settings. Introduce Room only when structured game-library data
  justifies it.
- Use a branded **dark-only** V1 theme. Disable Material dynamic color.
- Use the restrained crimson identity. The current `#C81E2E` brand value is provisional until
  checked against official brand assets; do not arbitrarily change the identity.
- Use adaptive layouts based on window size classes, not device orientation.
- Preserve accessibility and real-device compatibility.

Formal decisions are recorded in `Docs/decisions/` (ADR 0002–0010).

## Development principles

- Use a modular, maintainable architecture. Keep UI, domain/business logic, and data layers
  separated. Do not put business logic in composables or activities.
- Follow current Android development best practices and official Android guidance.
- Use lifecycle-aware state management (`ViewModel`, `collectAsStateWithLifecycle`,
  `StateFlow`/`Flow`). Never collect flows in composition without lifecycle awareness.
- Use one immutable screen `UiState` plus a consumable event channel/flow for one-off effects.
  Do not use replaying Boolean event flags.
- Handle permissions, runtime permission flows, and Android version differences explicitly.
- Prioritize performance, battery efficiency, accessibility, and reliability.
- Avoid unnecessary dependencies. Prefer the AndroidX/Kotlin standard stack and the
  platform APIs already present. Any new dependency must be free, open source, actively
  maintained, and justified in the task response before it is added.
- Prefer local-first functionality where practical. Never require a paid service or
  subscription for core functionality.
- Never fabricate device telemetry, benchmark results, FPS numbers, temperatures, device
  availability, or performance improvements. If a value is unavailable, show that it is
  unavailable and why.
- Do not claim that something was built, installed, or verified unless the command output
  confirms it.

## UI principles

- Professional dark gaming interface with a restrained crimson accent.
- Clean typography and generous, consistent spacing. Content first.
- Support portrait and landscape. Respect window insets, display cutouts, and large screens.
- Use compact bottom navigation and medium/expanded navigation rail based on window size classes.
- Do not use excessive cards, neon effects, glow, gradients used as decoration, or generic
  SaaS dashboard layouts. Functional artwork scrims are allowed for legibility.
- No advertisements, sponsored content, or affiliate placement.
- Follow `Docs/ARVEX-Design-System.md` and the images in `UI Reference Images/`. When a reference
  conflicts with approved direction, the approved direction wins.
- Home rules: **Recently Played** and **Installed Games** show game icon/logo artwork only —
  no visible game names and no nested card containers. Game names must remain available through
  accessibility descriptions, and missing artwork uses a fallback icon. **Discover** and
  **Suggested Games** may show rich artwork, titles, and descriptions, from a documented,
  legitimate source and with no sponsored placement.
- Icon-only game tiles need TalkBack labels, a button role, and a 48 dp minimum target. Game
tiles and Home cards use the 12 dp rounded-square shape.
- Performance Overview shows system CPU utilization only when it is reliably readable, plus RAM,
battery percentage, battery temperature (labelled as battery) and thermal status. Application CPU
usage is never shown as system CPU utilization, and thermal status is never shown as a temperature.
- Bundled artwork is original ARVEX artwork, publisher artwork with documented permission that covers
third-party application use, or neutral fallback artwork. Every external asset records its source,
date, licence, attribution and restrictions. Public availability is not a licence.
- Support font scaling to 200%; do not clip essential text.
- Do not show fake telemetry graphs, gauges, or waveforms. Any graph plots real samples with real
  axes and labels.

## Coding workflow

For every substantial task, follow the contextual activation and evidence gates in
`Docs/ARVEX-Engineering-Workflow.md`. In summary:

1. Inspect the relevant existing implementation and configuration.
2. Identify the objective, constraints, and dependencies.
3. Explain the proposed changes before making them.
4. List the files that will be affected.
5. Implement only the requested scope. Do not refactor unrelated code.
6. Run the appropriate build and tests (`Android/gradlew.bat`).
7. Report the actual verification results, including failures and warnings.
8. Document significant architectural decisions in `Docs/decisions/`.

Never rewrite working code unnecessarily. Never delete existing user work.
For large architectural changes, present a proposal and wait for approval.

## Technical honesty

Android apps are sandboxed. Do not promise functionality the platform does not allow:

- Apps cannot silently clear other apps' caches or private data.
- Ordinary apps cannot freely change CPU/GPU clock speeds or voltages.
- CPU/GPU temperature, thermal status, and FPS availability varies by device, vendor, and Android
  version. Thermal status is not a temperature in °C.
- Floating overlays require the "Display over other apps" special permission and are optional.
  The Gaming Bar's in-app panel must work without it.
- Screen capture requires explicit per-session user consent and a compliant foreground service
  with a visible notification. Secure/DRM content may not be capturable.
- Installed-app discovery is limited by Android package visibility rules. Do not use
  `QUERY_ALL_PACKAGES` without a documented, approved justification.
- Recently Played initially tracks ARVEX-initiated launches only. System-wide usage requires
  Usage Access, which is unresolved and not approved.
- Controller detection does not guarantee universal button remapping.
- Linux/PC gaming features depend on device hardware, kernel, vendor support, and installed
  clients. ARVEX does not bundle Linux, Steam, emulator cores, BIOS, ROMs, or PC infrastructure.
- The Store's initial scope is catalog browsing, product categories, verifiable offer information,
  and a local wishlist. Checkout, orders, gift cards, top-ups, purchases, DLC, and subscriptions
  are deferred until commercial, legal, provider, and platform-policy requirements are verified.
  Do not present an item as purchasable without a verified purchase route.

Performance Center is foreground-first with no background monitoring by default. Gaming Bar has no
persistent background operation by default, and audio recording is deferred. All such features must
degrade gracefully and explain the limitation in the UI.

## Location rules

- Project documentation: `Docs/`.
- Architectural decision records: `Docs/decisions/`.
- Shared agent skills: `.agents/skills/`.
- Product artwork and icons: `Icons/` and `UI Reference Images/`.
- Android app: `Android/`. Run Gradle from `Android/`, not from the repository root.
