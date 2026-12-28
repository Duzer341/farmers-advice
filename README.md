# Farmer's Advice

Not sure what to plant next? Farmer's Advice is a RuneLite plugin that helps you make use of the seeds and saplings you have, find farming patches, and keep track of your crops.

> **Development preview:** Farmer's Advice is still being tested and is not yet available in the official RuneLite Plugin Hub. Some crops, locations, travel options, and timers need more testing.

## What it can help with

- **Choose what to plant:** See suggestions based on your Farming level and supported seeds or saplings in your inventory, bank, and seed vault.
- **Find useful patches:** Pick the patches you want to use, or review suggested patches based on supported travel options and the distance you're willing to walk.
- **Plan ahead:** Select extra stops and see a supplies list before you leave. When your bank or seed vault is open, use **Highlight missing supplies** to help find matching visible items. Orange highlights show missing planting items; blue highlights suggest useful bank supplies when enabled.
- **Get directions:** Send a selected patch to the separate Shortest Path plugin to show a route.
- **Check your crops:** With RuneLite Time Tracking enabled, see last-observed patch states and estimated growth times in **Current patches**. Supported crops can also produce a notification when their estimated growth time passes while you are playing.

## Getting started

First, set up the development version using the instructions in the [preview notes](docs/development-preview-details.md#development-and-credits). Farmer’s Advice is not in the Plugin Hub yet. Then:

1. Enable RuneLite's built-in **Time Tracking** plugin and install and enable **Shortest Path** from the Plugin Hub.
2. Open Farmer's Advice from the RuneLite sidebar and follow the setup steps.
3. Open your bank and, if you use it your seed vault so the plugin can see what's stored there. You can reopen either to refresh its scan.
4. Choose your patches yourself, or use the travel-based suggestions and review which ones to add. You can change your choices later in Settings.
5. Check the advice on the main screen, gather your supplies, and select **Show route** when you're ready to travel.

Visit your patches with Time Tracking enabled so their states can be recorded. A patch may show as unknown until it has been observed.

## How the advice works

Farmer's Advice considers supported crops you have and the patches you've chosen. By default, it can put a nearby empty or weedy patch first using supplies in your inventory or a recent bank or seed vault scan, and tell you what to withdraw. Scans can become out of date; reopen storage to refresh them. Other possibilities can appear under **Also to consider**. If you'd rather prioritize the estimated XP of a crop, turn off **Prefer nearby patches** in Settings.

XP values are estimates for comparing crops, not a promise of the fastest XP per hour. Growth estimates can also be affected by disease and may be out of date. A patch's displayed state is based on the last time it was observed, so check it when you arrive.

Travel suggestions cover only some teleports, fairy rings, and other methods. Check that you have access and any required items before setting out. Patch choices currently apply to the RuneLite installation rather than separately to each character.

The plugin offers advice and routes; **you remain in control**. It does not withdraw items or perform farming actions for you. Tree seeds must still be prepared as saplings before planting.

## Help us improve

Testing the experimental patch icons with friends? See the [friends testing guide](docs/friends-testing.md).

We're working toward a beta release. If you find a problem or have an idea, please [open an issue](https://github.com/Duzer341/farmers-advice/issues) and tell us what you were doing, what you expected, and what happened. Screenshots can help too.

For more detail about the preview and its limitations, see the [development preview notes](docs/development-preview-details.md). Developers can also find offline test instructions in the [testing sandbox guide](docs/testing-sandbox.md).

## Contributors

- [Duzer341](https://github.com/Duzer341) — project owner, ideas, and hands-on playtesting.

## Credits

Farmer's Advice builds on [RuneLite's example plugin](https://github.com/runelite/example-plugin) and [Time Tracking](https://github.com/runelite/runelite/tree/master/runelite-client/src/main/java/net/runelite/client/plugins/timetracking/farming). Research and data references include [Farming Patch Advisor](https://github.com/Seadeadmeat/farming-patch-advisor), [Farm Run Autopilot](https://github.com/elzerma/farm-run-autopilot), its referenced Farming-Helper data, [Quest Helper](https://github.com/Zoinkwiz/quest-helper), and the [OSRS Wiki](https://oldschool.runescape.wiki/w/Seeds). Routes use [Shortest Path](https://github.com/Skretzo/shortest-path).

See [third-party notices](THIRD_PARTY_NOTICES.txt) for license information.
