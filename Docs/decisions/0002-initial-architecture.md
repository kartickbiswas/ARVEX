# ADR 0002 — Initial Architecture and Modularization

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** ARVEX project owner

## Context

ARVEX currently exists as a single-module Android Studio template (`:app`, package
`com.arvex.gaming`). The product is a long-term gaming ecosystem with five destinations and three
mandatory V1 modules, but there is no application architecture yet. The Phase 1 review concluded
that immediate multi-module extraction would add build complexity before there is code to
justify it, while a flat package layout would let boundaries erode.

## Decision

The owner approved the following architecture direction:

1. **Keep one Gradle module, `:app`, initially.** Do not create the previously sketched
   12-module graph.
2. **Organize code by feature**, with shared code in `core` packages:
   - `app/` — application shell, navigation host, `AppContainer`.
   - `core/designsystem/` — theme, tokens, shared UI.
   - `core/model/` — pure models (a package first, not a Gradle module).
   - `core/domain/` — use cases and repository contracts.
   - `core/data/` — repository implementations, data sources, mappers.
   - `feature/home`, `feature/gamespace`, `feature/portal`, `feature/store`,
     `feature/tools`, `feature/performance`, `feature/gamingbar`.
3. **Dependency direction:**
   - `feature/*` may depend on `core/*`.
   - `core/*` must not depend on `feature/*`.
   - Features must not import each other directly.
   - UI must not call Android data sources directly.
4. **Layers:**
   - UI: Compose screens, ViewModels, UI state.
   - Domain: pure Kotlin use cases and contracts; no Android imports.
   - Data: Android/platform gateways, repositories, mappers.
5. **Manual dependency injection:** an `AppContainer` created at the application boundary,
   providing lazily constructed dependencies. ViewModels receive dependencies through factories;
   services receive them through the container. No Hilt, Koin, or service locator initially.
6. **Staged modularization:** extract Gradle modules only when justified:
   - Stage 0: single `:app` with package boundaries.
   - Stage 1: extract `:core:designsystem` when the theme/components stabilize.
   - Stage 2: extract `:core:domain` and `:core:data` when repositories/use cases exist.
   - Stage 3: extract feature modules when ownership, test scope, or build time justifies it.
7. **State:** immutable screen `UiState` produced by a `ViewModel`, exposed as a read-only
   `StateFlow`, collected with lifecycle awareness. One-off effects use a consumable event
   channel/flow, not a Boolean flag.

## Consequences

- Phase 1 remains quick to build and easy to inspect.
- Package-by-feature keeps future extraction mechanical instead of forcing a large refactor.
- Manual DI is simple but will need revisiting as the graph and service count grow.
- The package tree must be enforced by review; without module boundaries, discipline is
  required.
- No module-level build caching or ownership isolation yet.

## Alternatives considered

- **Immediate multi-module architecture:** rejected because it adds Gradle complexity with no
  current code to isolate.
- **Package-by-layer only:** rejected because feature ownership and future extraction are less
  clear.
- **Hilt/Koin now:** rejected as unnecessary dependency and build cost for the first vertical
  slice.
- **Custom navigation/back stack:** rejected; official Android navigation APIs are preferred.

## Outstanding verification requirements

- Confirm exact package names after the first screens exist.
- Define concrete extraction thresholds after the first vertical slice.
- Verify release/R8 behavior once release builds are exercised.
- Re-evaluate DI when services and background work increase the graph.
