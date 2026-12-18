# Auction

Paper 26.3 auction-house plugin.

## Requirements
- Java 25
- Gradle 9.2+
- Paper 26.3

## Build
```bash
./gradlew build
```

The plugin is designed around the Bukkit/Paper public API and avoids NMS. A single JAR across future server versions is a compatibility goal, not a guarantee: API/runtime breaking changes may still require an update.

## Initial commands
- `/auction` — open the auction house
- `/auction reload` — reload configuration (permission: `auction.admin`)

## Currency
Currency is configured by a base material and a datapack item modifier resource key in `config.yml`. Modifier-based matching will only be enabled after the runtime adapter can safely apply and compare the modifier on the running server; it must never silently fall back to name/lore matching.
