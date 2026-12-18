# Auction

SQLite-backed auction house plugin for Paper 26.3 (Java 25).

## Build
```bash
gradle build
```
The GitHub Actions workflow builds the plugin and publishes the shaded JAR as an Actions artifact.

## Commands
- `/auction` — open the auction house
- `/auction sell <price>` — list the item in your main hand
- `/auction own` — view and cancel your active listings
- `/auction claim` — collect sale proceeds
- `/auction reload` — reload configuration (auction.admin)

Aliases: `/ah`, `/경매장`.

## Implemented
- SQLite listing persistence and serialized ItemStacks
- GUI browsing, pagination, purchase, own-listing cancellation
- Listing limits, duration expiry and offline item-return mailbox
- Seller proceeds stored as balances and claimed with `/auction claim`
- Currency counting/removal/grant for an ordinary configured base material
- Purchase settlement guarded by a SQLite transaction

## Currency modifier limitation
A datapack item modifier is a loot-function resource, not a Bukkit item predicate. Paper's public API does not expose a generic, side-effect-free "run arbitrary item modifier against this ItemStack" method. When `currency.item-modifier` is configured and `require-modifier-match: true`, currency matching intentionally fails closed instead of accepting counterfeit items by display name or lore. The modifier-backed currency feature is therefore **not implemented yet** and must not be treated as supported.

## Compatibility
The plugin avoids NMS and uses Bukkit/Paper public APIs. One JAR across future Minecraft versions cannot be guaranteed where server APIs or runtime behavior change.
