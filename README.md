# Farmer's Advice

An early development preview of a RuneLite farming plugin. It has not been submitted to the Plugin Hub. The expanded categories need in-game testing before their recommendations, locations and timers can be relied on.

## Recommendations

On first launch, setup shows inventory and bank scan status, lets you choose accessible patch locations, and lets you set the nearby distance from 1 to 250 map tiles (default 50). Open your bank while logged in to scan it; patch states require Time Tracking and visits to the patches. The seed vault is not supported yet. You can finish without scanning everything, defer setup until next launch, or revisit it from Settings. These settings currently apply to the plugin installation, while storage contents are session-only.

Open your bank while logged in and open Farmer's Advice in the RuneLite sidebar. The main screen suggests an eligible supported seed or sapling from your inventory and the last bank scan, and asks Shortest Path to identify a reachable enabled patch. Click **Show route** to draw the route. Open **Settings** to select patch types and enable accessible locations. The suggestion considers your base Farming level and whether you have enough for one patch. Categories include herbs, allotments, flowers, fruit trees, hardwood trees, hops, bushes and several specialist patches. The catalog is a preview and may not include every game item or special planting rule.

The main recommendation ranks eligible items by the catalog's XP score. The scores are approximate comparisons across crop types, not a guaranteed optimal farming plan. The XP score compares a healthy planting, relevant health-check XP and, where yields vary, generally one harvested item. Fruit tree scores include six fruits. Actual yields, bonuses, regrowth, disease, travel and time can change which choice is best; this is not an XP-per-hour calculation. Bank data is session-only and can become stale; the inventory is updated as items move. The panel shows the amounts in each location and indicates when the bank has not been scanned. Noted inventory items are not treated as ready to plant. The Seed Vault is not scanned. Tree seeds must first be grown into saplings; preparation advice is planned.

The **Plan your run** section offers nearby (within your selected map-tile distance) or all enabled extra patches. Tick the patches to include in the packing list; the list totals the recommended items, inventory and last bank scan, and flags shortages. Route buttons request individual routes; they do not optimize or automatically advance an itinerary. Nearby is geometric proximity, not a walking-distance guarantee. The current preview automatically chooses the highest catalog XP crop for each patch; manual crop selection is not yet available. Patches with unknown status are marked and need checking.

## Routing

Install and enable the separate **Shortest Path** plugin from the RuneLite Plugin Hub. Choose locations you can access, then request a route to the closest enabled patch in the chosen category. Shortest Path compares travel costs using its own transport and teleport settings, so the result may not be the geographically nearest patch. Other-plant locations start disabled; enable only those you can access. Some locations route to a farm area shared by multiple patches rather than a particular bed. Prifddinas allotment and flower routing remains unavailable until their coordinates are verified.

The regular tree locations retain their existing defaults. Auburnvale and the Farming Guild start disabled due to their access requirements. Choices persist in RuneLite configuration. The main planting recommendation and regular tree routing skip patches last observed occupied, including mature, checked, dead and diseased crops. Unknown, empty and weedy patches remain candidates. Harvestable or mature patches can appear separately under “Also to consider”. Observations may be stale. Routing for other categories does not yet filter by patch status, and routing does not automatically account for quest or other unlocks. After changing a choice, request a new route; the previous line stays until replaced or cleared through Shortest Path. Locations beyond regular trees have not yet been verified in-game. No client input or game action is automated.

## Patch observations and notifications

Enable RuneLite's built-in **Time Tracking** plugin and visit patches to let it record their state. Farmer's Advice reads its per-character records and displays the last observed state and age. A patch is unknown until observed. The new categories use RuneLite's farming-state decoder; their display and location mappings still need playtesting.

For supported growing crops on normal worlds, the plugin estimates when a patch may be ready. If the estimate passes during the active session, it can send a RuneLite notification. Disease can delay or prevent completion; stale observations and estimates are not confirmation. Observed mature or harvestable states are shown separately. Some special crops have no estimate, and estimates are disabled on seasonal worlds. Old records already due when loaded do not trigger retroactive notifications. RuneLite notification settings control how alerts appear. Time Tracking must remain enabled to update records.

## Further work

- Verify the expanded catalog, quantities, XP scores, patch mappings, routes and notification behavior in-game.
- Add seed vault support as a distinct, opt-in source: scan when opened, distinguish unscanned from empty, show the last scan and vault quantities separately, and include vault withdrawals in preparation advice. Confirm RuneLite container events and account/profile behavior in-game before relying on cached data; avoid double-counting transfers. Consider access to the Farming Guild and user-selected collection routes.
- Support more crops and storage, including advising when it is useful to prepare tree seeds as saplings and choosing a different crop for a selected patch.
- Add access and unlock checks, status-aware routing, and routing to a specific selected or completed patch.
- Test account switching, bank freshness, disease, game updates and the interface before Hub submission.

## Development and credits

Use a Java 11 or 17 JDK, then run `./gradlew test` and `./gradlew run`. For Jagex accounts see [RuneLite's login guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts). The development client needs manual in-game testing.

The build is based on [RuneLite's example plugin](https://github.com/runelite/example-plugin). The farming decoder is adapted from [RuneLite Time Tracking](https://github.com/runelite/runelite/tree/master/runelite-client/src/main/java/net/runelite/client/plugins/timetracking/farming). Crop catalog and location references include [Farming Patch Advisor](https://github.com/Seadeadmeat/farming-patch-advisor), [Farm Run Autopilot](https://github.com/elzerma/farm-run-autopilot), its referenced Farming-Helper data, and the [OSRS Wiki](https://oldschool.runescape.wiki/w/Seeds). Regular tree coordinates were checked against [Quest Helper](https://github.com/Zoinkwiz/quest-helper/blob/master/src/main/java/com/questhelper/helpers/mischelpers/farmruns/TreeRun.java). Routing uses the [Shortest Path message API](https://github.com/Skretzo/shortest-path/blob/master/docs/Cross-plugin-communication.md). See `THIRD_PARTY_NOTICES.txt` for license notices.
