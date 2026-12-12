# ADR 0005 — Store Initial Scope

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** ARVEX project owner

## Context

The Store is one of five approved destinations, but the Phase 1 review found that a full commerce
model (in-game purchases, DLC, subscriptions, checkout, orders) depends on provider agreements,
Google Play billing policy, regional/legal requirements, and tax handling. None of those are
verified.

## Decision

1. **The Store remains an approved primary destination.**
2. **Initial scope:**
   - Catalog browsing.
   - Product categories.
   - Verifiable offer information.
   - Local wishlist.
3. **Deferred until commercial, provider, legal, and platform-policy requirements are verified:**
   - Checkout.
   - Orders and transaction history.
   - Gift-card redemption or sales.
   - In-game top-ups.
   - Game purchases.
   - DLC and expansions.
   - Subscriptions.
4. **Do not represent an item as purchasable when no verified purchase route exists.**
   Unavailable purchase actions must be explained, not shown as broken buttons.
5. **Do not store payment data.** Any future payment flow must use an approved provider/SDK and
   follow platform policy.
6. **Do not fabricate offers, prices, discounts, availability, or countdowns.**

## Consequences

- Store V1 can be useful without a checkout pipeline.
- Wishlist can be implemented locally and migrated later.
- The product may appear incomplete for purchase-oriented users until the commercial model is
  approved; this is preferable to a non-compliant or misleading flow.
- Store data architecture and networking remain deferred.

## Alternatives considered

- **Full commerce in V1:** rejected; policy/partner/legal requirements are unverified.
- **Hide the Store until checkout exists:** rejected; the destination is approved and catalog +
  wishlist have value.
- **Local orders:** rejected; an order without a transaction is misleading.

## Outstanding verification requirements

- Select a commerce provider and confirm Google Play billing applicability.
- Verify publisher/partner agreements for third-party digital goods.
- Verify regional availability, tax, refund, and consumer-protection requirements.
- Approve the catalog and offer data source.
- Define account/identity requirements.
- Verify Google Play policy for the final Store model.
