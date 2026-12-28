# Patch reminder development

An experimental opt-in overlay is available on this branch for the Farming Guild flower patch only. Enable **Flower patch icons (test)** in Settings, then right-click and inspect that patch to select its physical tile. The overlay is temporary and session-only. It is not part of the submitted Hub version and needs supervised in-game testing.

The overlay uses inspection and confirmed action messages only when tied to a recent player action on the selected tile. Unknown care state is not presented as a confirmed need. It draws only items in inventory, and stops showing the reminder after two minutes or when you move away. Current limitations: no paired-bed support, no other patch types, no configurable compost preference, no tool-leprechaun supply detection, limited can variants, and no guarantee the seed icon appears for every empty-patch inspection. Water state is unknown when inspecting an existing crop; the prototype may offer water after it observes a planting, but does not infer watering success merely from a click.

The existing route destination is not always a patch location: the Farming Guild north and south allotments share the same `WorldPoint`, as do paired allotments at several other sites. A route result cannot identify which bed was selected. Placing an icon at that point would imply a precision the data does not provide.

Time Tracking provides last-observed growth states, but the current `FarmObservation` does not record verified compost or watering status. Holding compost or a watering can is not evidence a patch needs either. Advice can change as soon as a patch becomes occupied, so an icon cannot simply follow the current advice after planting.

Before connecting reminders to an overlay:

1. Map an observed scene object to the exact selected patch, including paired beds; suppress ambiguous or stale matches. Verify actual game coordinates and object transitions under supervised playtesting.
2. Retain a stable, per-character selected-patch identity through planting. Clear it on account change, leaving the area, disabling the setting, or unrecognized transitions.
3. Establish which care states are reliably observable for each crop and patch. Treat unavailable care state as unknown, not as needing treatment. Confirm actions actually succeeded and handle changing growth stages.
4. Draw the correct carried item icon only for an applicable, confirmed action; avoid obstructing interaction. Add opt-in controls and validate Hub rules.
5. Cover object identification, stale state, inventory, settings, account changes and post-plant transitions with sandbox tests, then verify placement and lifecycle in the live client with the player present.

The local model independently flagged shared destinations and advice changes as issues; its suggestions about specific varbit meanings need verification rather than being treated as game facts.

## Supervised observation: Farming Guild

- The player identified the upper allotment on a north-up screen as the north bed. Both tracked beds initially contained watermelons; after the player harvested only the north bed, the N entry disappeared and the S entry remained harvestable. This verifies the current N/S status labels for this scenario, but does not establish exact world coordinates or scene-object identity.
- The flower entry disappeared after the player cleared dead limpwurt and reappeared as growing limpwurt after planting, following a short refresh delay.
- Inspecting the growing, untreated flower patch reported “The soil has not been treated.” After watering, inspection still reported untreated soil and did not explicitly state whether the plant was watered.
- The player's normal compost action produced “You treat the flower patch with compost.” A later inspection reported “The soil has been treated with compost.” These observed messages are promising evidence for compost state; associating a message with the correct physical patch and avoiding stale observations still require implementation and testing.

## Supervised overlay prototype test

With the opt-in prototype enabled, the player inspected the empty Farming Guild flower patch while carrying limpwurt seed and compost. The inspection reported the patch was empty and weeded, and the seed and compost icons appeared near the patch. After planting the seed and applying compost, those icons disappeared and a watering-can icon appeared. After the player used the can on the patch, the watering icon disappeared. This validates one supervised sequence only; the prototype deliberately hides that reminder on a water attempt and does not prove the server accepted the watering action. The seed icon appeared near the patch edge, so placement and readability still need refinement. Automatic patch recognition without Inspect and support for other patches remain unimplemented.
