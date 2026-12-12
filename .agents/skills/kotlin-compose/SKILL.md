---
name: Kotlin and Jetpack Compose
description: Write idiomatic Kotlin and performant Jetpack Compose UI for ARVEX, including state hoisting, lifecycle-aware collection, stability, and recomposition control.
---

# Kotlin and Jetpack Compose

## Kotlin

- Prefer immutable `val`, data classes, sealed interfaces, and exhaustive `when`.
- Keep functions small and expression-oriented. Avoid deep nesting and boolean parameter soup.
- Use coroutines with structured concurrency: `viewModelScope`, `rememberCoroutineScope`, and
  injected dispatchers. Never use `GlobalScope`.
- Model UI state as one immutable `data class` per screen with an explicit `sealed interface`
  for one-off events; do not expose `MutableStateFlow` outside the `ViewModel`.
- Avoid platform types leaking from Java APIs; annotate nullability at the boundary.

## Compose fundamentals

- Hoist state: composables receive values and lambdas, `ViewModel` owns screen state.
- Collect with `collectAsStateWithLifecycle()`; never collect a `StateFlow` with
  `collectAsState()` in a screen that can be backgrounded.
- Use `remember` only for values derived from composition inputs; use `rememberSaveable` for
  state that must survive process death.
- Use stable keys in `LazyColumn`/`LazyRow`/`LazyVerticalGrid` (`key = { it.id }`).
- Avoid allocating lambdas/objects in hot composables; prefer method references or
  `remember`ed callbacks when it measurably matters.
- Use `derivedStateOf` for values that change less often than their inputs.
- Prefer `Modifier` parameters in public composables and apply them to the root element.
- Do not pass `ViewModel` into leaf composables; pass state and events.

## Performance

- Keep composables side-effect free. Use `LaunchedEffect`, `DisposableEffect`, and
  `SideEffect` correctly and with stable keys.
- Avoid reading frequently changing state deep in a large composition; move reads down.
- Use `Lazy*` for lists, not `Column` + `forEach` for unbounded content.
- Measure before optimizing with Layout Inspector, Composition Tracing, or Macrobenchmark.
  Do not add complexity on a hunch.

## Navigation and scaffolding

- Screens should be self-contained and not depend on each other's internals.
- Keep navigation arguments small and serializable; do not pass large objects through routes.
- Handle back navigation, predictive back where supported, and state restoration explicitly.
