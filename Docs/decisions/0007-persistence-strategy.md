# ADR 0007 — Persistence Strategy

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** ARVEX project owner

## Context

ARVEX needs local settings, a game library/collections, and a wishlist. The Phase 1 review warned
against adding both DataStore and Room prematurely and against storing "orders" locally. The app
has no persistence dependency yet.

## Decision

1. **DataStore is the initial persistence mechanism for application settings**, including theme
   preferences (if any), Gaming Bar configuration, and small key/value state.
2. **Introduce Room when structured game-library data justifies it.** Examples: game metadata
   cache, favorites/collections with relationships, usage history, or wishlist queries. Do not add
   Room before a schema need exists.
3. **Do not store orders, transaction history, or payment data locally.** Those require a verified
   provider and server-authoritative records.
4. **Define a schema and migration strategy before shipping persisted user data.**
5. **Prefer local-first behavior** where practical; remote sync is not part of V1.
6. **Protect sensitive preferences** with appropriate platform storage/encryption if introduced.
7. **Respect backup rules**; do not back up data that should remain device-local.

## Consequences

- Settings can be implemented with a small, well-supported dependency.
- The game library can start simple and move to Room without committing early.
- Two persistence mechanisms may coexist later; each has a clear responsibility.
- No premature ORM or schema.

## Alternatives considered

- **Room for everything now:** rejected; unnecessary for settings.
- **DataStore only forever:** rejected for relational library/collection queries.
- **Local order storage:** rejected.
- **Server-first persistence:** rejected for V1; adds network/account complexity.

## Outstanding verification requirements

- Define the initial settings schema.
- Decide when Room is justified and approve the dependency.
- Define migration and backup behavior.
- Decide whether any stored data requires encryption.
- Verify DataStore behavior across process death and upgrades.
