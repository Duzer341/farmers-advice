# Beta sandbox playtest

This report maps the agreed travel-to-patch flow to offline automated scenarios. The sandbox runs the real plugin and sidebar with a simulated RuneLite client and deliberately synthetic Shortest Path responses. It never opens the game or uses a player account. Synthetic straight-line paths have no collision map; these tests establish how the plugin responds to the supplied results, not that a teleport, walk, patch coordinate or game event works in OSRS.

| Flow step | Offline coverage | Remaining beta check |
| --- | --- | --- |
| Choose distance; inspect travel unlocks | Varrock at 25 Magic, Camelot at 45, fairy-ring lock/unlock, max-walk limit changes and rescan; no known travel. | In-game unlock detection, rune/staff/pouch and teleport availability remain incomplete. |
| Assess each patch and route | Multiple patch types, 44/45, 64/65 and 84/85 Farming Guild tiers, short/long/unknown routes, backend failure, timeout, stale replies, retry. | Confirm actual Shortest Path results and routes, access restrictions and patch coordinates for initial beta scope. |
| Review and save choices | Add multi-type Camelot results, preserve explicit exclusions, keep unknown paths out of confirmed suggestions, retain choices after unlock changes. | Verify flow and readability in the real sidebar; patch choices are currently installation-wide rather than per-character. |
| Scan supplies and recommend | Nearby carried seeds, higher-XP alternate, occupied patch, toggling preference, bank/vault/inventory transfers, placeholders, noted items. | Verify vault/bank events and stale snapshots through real interactions; snapshots are not continuous truth. |
| Route and track | Route on/off, cancellation and delayed results, dead-tree clear, growing tree estimate and one-time alert; seasonal worlds avoid growth estimates. | Verify on-screen routing, growth and notifications with real Time Tracking observations. |
| Reassess safely | Magic unlock, walking-limit change and interrupted scans; profile changes clear prior stored supplies, patch observations and pending route requests. | Test character changes and character-profile transitions in RuneLite. Unlock detection is deliberately incomplete. |

A sandbox regression reproduced a prior-character patch remaining visible immediately after a profile switch. The plugin now clears account-specific snapshots and pending work when the profile changes or becomes temporarily unavailable; it waits for a profile before scanning storage and then scans an already-open bank after the profile becomes available. Both profile-first and inventory-event-first bank recovery orders are covered, as is recovery for an open seed vault. A mock cannot establish the actual timing or ordering of events in RuneLite, so this still needs a supervised live check.

## Suggested live beta checklist

1. With known supplies, scan bank and vault; withdraw and deposit items, and compare quantities and highlights.
2. Confirm the nearby patch recommendation, higher-XP alternative, disabled-patch behavior, and turning a route on and off.
3. Plant or clear a supported patch and verify Time Tracking status, growth estimate and notification when naturally due.
4. Run setup with one known teleport or fairy ring; compare one actual walking route and patch access with the scan's result.
5. If available, switch characters or temporarily log out; confirm no old-character crops, supplies or pending route appear.

See `testing-sandbox.md` for commands and generated sidebar previews.

## Flowchart gaps that remain

- The flowchart envisioned displaying a walking distance alongside proposed patches. Current travel suggestions group verified patch names by arrival and apply the limit, but do not show a per-patch walking distance.
- Unknown routes are summarized for manual checking rather than offered as individually selectable unknown entries. Users can manually choose locations in settings.
- Changes to detected unlocks prompt the player to scan again; they do not automatically recalculate the proposed pool. Coverage of item, quest and area access remains partial.
- The sandbox does not independently validate RuneLite's varbits, real route paths, teleport requirements or patch IDs. A fake path can make an incorrect data mapping appear to work.
