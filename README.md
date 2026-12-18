# Auction

SQLite-backed auction house plugin for Paper 26.3 (Java 25).

## Build
```bash
gradle build
```
GitHub Actions builds the plugin and publishes the shaded JAR as an Actions artifact.

## Commands
- `/auction` — open the auction house
- `/auction sell <price>` — list the item in your main hand
- `/auction own` — view and cancel your active listings
- `/auction claim` — collect sale proceeds
- `/auction search <keyword> [newest|oldest|price_asc|price_desc]` — search by item material, custom display name, seller or listing ID
- `/auction reload` — reload configuration (auction.admin)

Aliases: `/ah`, `/경매장`.

## Auction GUI
The GUI has 45 listing slots and controls for previous/next page, price ascending/descending, newest and oldest listings. Search results keep their filter and sort selection while paging.

## Currency item modifier
Set `currency.base-material` to the input material and `currency.item-modifier` to a loaded datapack item modifier resource location, such as `example:currency/coin`.

The plugin creates a canonical currency item by applying the configured modifier to one base item using vanilla `/item modify`. It temporarily places a clone in the player's offhand, runs the command as console, checks command success through a scoreboard result, reads the modified stack, and restores the original offhand in a `finally` block. The resulting full item data/components are compared with currency stacks; display name or lore alone are never trusted.

**Modifier constraints:** the modifier must be deterministic and should only transform item data. Do not use random, player/entity, location, or other loot-context-dependent functions. The first player who triggers currency evaluation is used as the command target, but the output is cached for the plugin session. Ensure the datapack is loaded and the modifier resource location is valid. If execution fails, currency matching fails closed and the buyer is not charged.

## Implemented
- SQLite listing persistence and serialized ItemStacks
- GUI browsing, pagination, purchase, own-listing cancellation
- Listing limits, duration expiry and offline item-return mailbox
- Seller proceeds stored as balances and claimed with `/auction claim`
- Base material + datapack Item Modifier currency template, matching, removal and grants
- Purchase settlement guarded by a SQLite transaction

## Compatibility
The plugin avoids NMS and uses Bukkit/Paper public APIs plus vanilla commands. A single JAR across future Minecraft versions cannot be guaranteed where server APIs or command syntax change.
