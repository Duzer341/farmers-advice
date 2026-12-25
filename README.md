# Farmer's Advice

Early development preview of a RuneLite Plugin Hub plugin. This is not yet a completed farming planner or submitted to the Hub.

## Current preview

Open the bank while logged in. The sidebar panel recommends an oak or willow sapling observed in the bank, subject to the player's base Farming level, ranked by XP for planting and checking the health of a surviving tree. It covers only these two saplings; it does not treat an unlisted crop as unavailable. The panel displays the scanned count of each supported sapling and your base Farming level to help diagnose missing recommendations. Bank information is session-only and can become stale. The Seed Vault and inventory are not yet scanned. Tree seeds need to be grown into saplings before planting.

XP sources: [Oak](https://oldschool.runescape.wiki/w/Oak_tree_%28Farming%29) and [Willow](https://oldschool.runescape.wiki/w/Willow_tree_%28Farming%29). The calculation assumes a healthy tree, not guaranteed survival or XP per hour. The Willow wiki page lists 25 planting and 1456.5 checking XP.

## Tree patch routing

Install and enable the separate Shortest Path plugin from the RuneLite Plugin Hub. In the Farmer's Advice sidebar, select which regular tree patches you want to consider, then click **Route to closest tree patch**. Shortest Path compares travel costs using its own transport and teleport settings and shows a route to the least costly reachable enabled patch. It may not be the geographically nearest patch. This feature does not check whether a patch is planted, empty, diseased, or unlocked; verify access and patch status yourself. Auburnvale requires quest access and is off by default; the Farming Guild is off by default and requires at least level 65 Farming. The other listed regular tree patches start enabled. Toggle these choices to match your account; choices persist in RuneLite configuration. After changing a choice, request a new route; the previous line stays until replaced or cleared through Shortest Path. No client input or game action is automated.

Patch coordinates were cross-checked with [Quest Helper's tree run](https://github.com/Zoinkwiz/quest-helper/blob/master/src/main/java/com/questhelper/helpers/mischelpers/farmruns/TreeRun.java). The integration uses the [Shortest Path plugin message API](https://github.com/Skretzo/shortest-path/blob/master/docs/Cross-plugin-communication.md). In-game navigation and endpoint accuracy still require user testing.

## Planned

- Expand and verify crop XP, quantities, seed/sapling handling, and storage coverage.
- Suggest preparing tree seeds (such as an acorn) into saplings when useful; explain required supplies and preparation, leaving all actions to the player.
- Expand automatic access and unlock checks and show individual patch states.
- Track per-patch growth and provide readiness notifications.
- Add routing to a manually selected or ready patch and expand beyond regular trees.
- Test account switching, bank freshness, disease, game updates, and in-game UI before Hub submission.

## Development

Use a Java 11 or 17 JDK, then run `./gradlew test` and `./gradlew run`. For Jagex accounts see [RuneLite's login guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts). The development client needs manual in-game testing.

The Gradle setup is based on [RuneLite's example plugin](https://github.com/runelite/example-plugin). Farming Patch Advisor was consulted as a reference; no source code has been copied from it. Shortest Path is a separate optional plugin.
