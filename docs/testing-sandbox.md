# Offline farming sandbox

`FarmingSandbox` exercises the real Farmer's Advice plugin and sidebar with a simulated RuneLite client. It does not launch the game, connect to a server, access accounts, or perform game actions. Tests live in `src/test/java/com/farmersadvice/FarmingSandboxTest.java`.

Run these scenarios with Java 11 or 17:

```sh
./gradlew test --tests com.farmersadvice.FarmingSandboxTest --tests com.farmersadvice.FlowchartSandboxTest
```

Run the complete test suite with `./gradlew test`. The test dependency on Mockito is test-only; it is not packaged as a plugin dependency.

The harness delivers RuneLite event objects through an event bus, supplies fake inventory and profile observations, queues client-thread work, drives the real Swing panel, and records outgoing plugin messages. Tests can answer Shortest Path queries, advance a controllable farming clock, and fire a scheduled timeout. It uses synthetic data and controlled responses; it does not simulate an OSRS server, verify real-world coordinates or walking routes, or check that Jagex and RuneLite send the assumed events. Live testing remains necessary.

Scenarios cover nearby planting followed by an occupied patch, changing the nearby preference, a higher-XP route, matching and replaced route targets, cancellation and late responses, timeouts, bank/vault transfers, character switching and logout, and a one-time growth estimate notification. Each run renders the actual sidebar with synthetic data at 220 and 300 pixels to `build/reports/farming-sandbox/`. These previews use the test JVM's Swing theme and are not pixel-perfect RuneLite screenshots.

For the flowchart coverage, findings, and live beta checklist, see [beta-sandbox-playtest.md](beta-sandbox-playtest.md).
