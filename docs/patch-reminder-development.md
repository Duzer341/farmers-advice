# Patch reminder development

This feature is not yet connected to the sidebar or game overlay. The standalone `PatchCareReminder` decisions and tests are scaffolding, not a player-facing feature.

The existing route destination is not always a patch location: the Farming Guild north and south allotments share the same `WorldPoint`, as do paired allotments at several other sites. A route result cannot identify which bed was selected. Placing an icon at that point would imply a precision the data does not provide.

Time Tracking provides last-observed growth states, but the current `FarmObservation` does not record verified compost or watering status. Holding compost or a watering can is not evidence a patch needs either. Advice can change as soon as a patch becomes occupied, so an icon cannot simply follow the current advice after planting.

Before connecting reminders to an overlay:

1. Map an observed scene object to the exact selected patch, including paired beds; suppress ambiguous or stale matches. Verify actual game coordinates and object transitions under supervised playtesting.
2. Retain a stable, per-character selected-patch identity through planting. Clear it on account change, leaving the area, disabling the setting, or unrecognized transitions.
3. Establish which care states are reliably observable for each crop and patch. Treat unavailable care state as unknown, not as needing treatment. Confirm actions actually succeeded and handle changing growth stages.
4. Draw the correct carried item icon only for an applicable, confirmed action; avoid obstructing interaction. Add opt-in controls and validate Hub rules.
5. Cover object identification, stale state, inventory, settings, account changes and post-plant transitions with sandbox tests, then verify placement and lifecycle in the live client with the player present.

The local model independently flagged shared destinations and advice changes as issues; its suggestions about specific varbit meanings need verification rather than being treated as game facts.
