# Friends testing: patch icons

This is an early development preview, not the version submitted to the Plugin Hub. The new patch icons are experimental and may not work at every location or with every crop. Your character and crops can still be affected by the normal game mechanics; the plugin only displays advice and does not play for you.

## Get started on Windows

Install Git and a Java 11 or 17 JDK. Open PowerShell and run:

```powershell
git clone --branch codex/patch-reminders https://github.com/Duzer341/farmers-advice.git
cd farmers-advice
.\gradlew.bat run
```

For a later update, close the development client, open PowerShell in that folder, and run `git pull --ff-only` followed by `.\gradlew.bat run`. Use RuneLite's [Jagex account login instructions](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts) if needed. Enable RuneLite Time Tracking and install Shortest Path for the other features.

## Try the icons

1. Enable your chosen patches in Farmer's Advice settings and enable **Patch icons (beta)**.
2. Bring suitable plantable seeds or a sapling and, if desired, compost and a filled watering can.
3. At a supported enabled patch, use **Inspect**. When its state is recognized, look above that patch for the suggested item icons. Try planting, composting, or watering yourself and watch for changes. Reinspect if needed.
4. Try flowers, allotments, herbs, trees, and other types you can access. Try different patch states and disabled settings too.

The icon is based on a recent inspection and fades after two minutes. It does not reliably detect every special patch or inspection message. Some neighboring beds cannot yet be distinguished reliably when one is disabled, so icons may be suppressed. Watering and compost indications can be unknown; absence of an icon is not proof that a patch has been cared for. Do not rely on the preview to protect crops.

## Report what you find

[Open a bug report](https://github.com/Duzer341/farmers-advice/issues/new?template=bug_report.yml). Tell us the location and patch type, what was planted, what items you carried, what you expected, and what you saw. A screenshot helps. Please remove private details and never share account passwords or login codes. Include the short version shown by `git rev-parse --short HEAD` in PowerShell.
