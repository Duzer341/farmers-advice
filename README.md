# Farmer's Advice

Early development preview of a RuneLite Plugin Hub plugin. This is not yet a completed farming planner or submitted to the Hub.

## Current preview

Open the bank while logged in. The sidebar panel recommends an oak or willow sapling observed in the bank, subject to the player's base Farming level, ranked by XP for planting and checking the health of a surviving tree. It covers only these two saplings; it does not treat an unlisted crop as unavailable. The panel displays the scanned count of each supported sapling and your base Farming level to help diagnose missing recommendations. Bank information is session-only and can become stale. The Seed Vault and inventory are not yet scanned. Tree seeds need to be grown into saplings before planting.

XP sources: [Oak](https://oldschool.runescape.wiki/w/Oak_tree_%28Farming%29) and [Willow](https://oldschool.runescape.wiki/w/Willow_tree_%28Farming%29). The calculation assumes a healthy tree, not guaranteed survival or XP per hour. The Willow wiki page lists 25 planting and 1456.5 checking XP.

## Planned

- Expand and verify crop XP, quantities, seed/sapling handling, and storage coverage.
- Suggest preparing tree seeds (such as an acorn) into saplings when useful; explain required supplies and preparation, leaving all actions to the player.
- Include or avoid individual patches, handle unlocks, and show uncertain state.
- Track per-patch growth and provide readiness notifications.
- Optional Shortest Path integration to a selected patch, with a clear fallback if unavailable.
- Test account switching, bank freshness, disease, game updates, and in-game UI before Hub submission.

## Development

Use a Java 11 JDK, then run `./gradlew test` and `./gradlew run`. For Jagex accounts see [RuneLite's login guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts). The development client needs manual in-game testing.

The Gradle setup is based on [RuneLite's example plugin](https://github.com/runelite/example-plugin). Farming Patch Advisor was consulted as a reference; no source code has been copied from it. Shortest Path is a separate optional plugin.
