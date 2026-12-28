package com.farmersadvice;

import java.util.HashMap;
import java.util.EnumSet;
import java.util.EnumMap;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.Map;
import java.util.List;
import java.util.HashSet;
import java.util.LinkedHashMap;
import com.farmersadvice.tracking.FarmObservation;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.Notifier;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

@PluginDescriptor(name = "Farmer's Advice", description = "Recommends crops from your bank")
public class FarmersAdvicePlugin extends Plugin
{
    @Inject private Client client;
    @Inject private ClientThread clientThread;
    @Inject private ClientToolbar toolbar;
    @Inject private ItemManager itemManager;
    @Inject private EventBus eventBus;
    @Inject private ConfigManager configManager;
    @Inject private ScheduledExecutorService executor;
    @Inject private Notifier notifier;
    @Inject private OverlayManager overlayManager;
    @Inject private SupplyHighlightOverlay supplyOverlay;
    @Inject private PatchReminderOverlay patchReminderOverlay;
    // Wall clock is replaceable by the offline scenario tests.
    private java.time.Clock clock = java.time.Clock.systemUTC();
    private Boolean storageOpen;
    private boolean adviceBankOpen, adviceVaultOpen, nearbyBankFresh, nearbyVaultFresh;
    private static final String CONFIG_GROUP = "farmersadvice";
    private String travelRouteQuery;
    private String travelRouteProfile;
    private int travelRouteIndex;
    private long travelRouteStarted;
    private ScheduledFuture<?> travelRouteTimeout;
    private final List<TravelOpportunity> routeOpportunities = new java.util.ArrayList<>();
    private List<ArrivalPatchPlanner.Check> arrivalChecks = java.util.Collections.emptyList();
    private final Map<ArrivalPatchPlanner.Arrival, Set<String>> arrivalMatches = new LinkedHashMap<>();
    private int arrivalUnknown;
    private final Set<String> arrivalUnverified = new java.util.LinkedHashSet<>();
    private int arrivalWalkLimit;
    private String adviceQuery;
    private String adviceKey;
    private AdvicePlan advicePlan;
    private AdvicePlan higherXpPlan, pendingHigherPlan;
    private boolean nearbyAdvice, pendingHigherXp;
    private WorldPoint adviceReachable;
    private WorldPoint adviceTarget;
    private String adviceLocation;
    private ScheduledFuture<?> adviceTimeout;
    private String pendingRoute;
    private WorldPoint pendingAlso;
    private boolean pendingAlsoToggle;
    private WorldPoint activeAlso, activeAlsoTarget;
    private String clearTargetQuery;
    private ScheduledFuture<?> clearTargetTimeout;
    private Set<WorldPoint> pendingTargets;
    private ScheduledFuture<?> routeTimeout;
    private final Map<Integer, Integer> bank = new HashMap<>();
    private final Map<Integer, Integer> vault = new HashMap<>();
    private boolean vaultSeen;
    private boolean vaultWasOpen;
    private final Map<Integer, Integer> inventory = new HashMap<>();
    private boolean bankSeen;
    private boolean inventorySeen;
    private final TravelEvidence travelEvidence = new TravelEvidence();
    private final Map<Integer, Integer> travelBank = travelEvidence.bank;
    private final Map<Integer, Integer> travelInventory = travelEvidence.inventory;
    private final Map<Integer, Integer> travelWorn = travelEvidence.worn;
    private volatile String travelProfile;
    private FarmersAdvicePanel panel;
    private FarmPlannerPanel otherPanel;
    private Map<WorldPoint, FarmPatch> pendingFarmTargets;
    private final List<FarmPatch> allFarmPatches = FarmPatch.all();
    private final Map<String, FarmObservation> farmStates = new HashMap<>();
    private final Set<String> alertedFarmPatches = new HashSet<>();
    private NavigationButton navButton;
    private volatile boolean running;
    private final Map<TreePatch, TreePatchStatus> patchStates = new EnumMap<>(TreePatch.class);
    private final Set<TreePatch> alertedPatches = EnumSet.noneOf(TreePatch.class);
    private String patchProfile;
    private int patchRefreshTicks;
    private int adviceRecheckTicks;
    private int trackedPositionTicks;
    private WorldPoint lastTrackedPosition;
    private String travelUnlockSnapshot;
    private String travelSuppliesSnapshot;

    @Override protected void startUp()
    {
        running = true;
        Set<TreePatch> enabled = EnumSet.noneOf(TreePatch.class);
        for (TreePatch patch : TreePatch.values())
        {
            String value = configManager.getConfiguration(CONFIG_GROUP, "patch_" + patch.name());
            if (value == null ? patch.defaultEnabled : Boolean.parseBoolean(value)) enabled.add(patch);
        }
        Map<String, Boolean> otherEnabled = new HashMap<>();
        for (FarmPatch patch : allFarmPatches)
            otherEnabled.put(patch.id, Boolean.parseBoolean(configManager.getConfiguration(CONFIG_GROUP, "other_" + patch.id)));
        otherPanel = new FarmPlannerPanel(otherEnabled, this::requestFarmRoute, (patch, selected) -> {
            configManager.setConfiguration(CONFIG_GROUP, "other_" + patch.id, selected);
            clientThread.invokeLater(() -> {
                cancelPendingRoute();
                if (running && otherPanel != null) otherPanel.routeStatus("Choices changed. Request a new route.");
                refreshAdvice();
            });
        });
        panel = new FarmersAdvicePanel(enabled, this::requestRoute, this::setTreeChoice, otherPanel, () -> clientThread.invokeLater(this::showAdviceRoute), this::requestAlsoRoute,
            !Boolean.parseBoolean(configManager.getConfiguration(CONFIG_GROUP, "setupCompleted")), nearbyTiles(),
            value -> {
                configManager.setConfiguration(CONFIG_GROUP, "nearbyTiles", value);
                clientThread.invokeLater(this::refreshAdvice);
            }, maxWalkTiles(), value -> {
                configManager.setConfiguration(CONFIG_GROUP, "maxWalkTiles", value);
                clientThread.invokeLater(() -> { cancelTravelRoutes(); refreshTravel();
                    if (panel != null) panel.travelScanStatus("Walking limit changed. Scan again."); });
            }, Boolean.parseBoolean(configManager.getConfiguration(CONFIG_GROUP, "setupLocationsDone")),
            Boolean.parseBoolean(configManager.getConfiguration(CONFIG_GROUP, "setupTravelDone")),
            step -> configManager.setConfiguration(CONFIG_GROUP, "setup" + ("locations".equals(step) ? "Locations" : "Travel") + "Done", true),
            () -> configManager.setConfiguration(CONFIG_GROUP, "setupCompleted", true));
        panel.setAlsoToggleHandler(this::toggleAlsoRoute);
        panel.setNearbyPreference(preferNearby(), value -> {
            configManager.setConfiguration(CONFIG_GROUP, "preferNearby", value);
            clientThread.invokeLater(this::refreshAdvice);
        });
        panel.setHigherXpHandler(this::requestHigherXpRoute);
        patchReminderOverlay.setLocationEnabled((type, point) -> PatchReminderKinds.enabledAt(type, point.getRegionID(),
            client.getRealSkillLevel(Skill.FARMING), enabledTrees(), enabledOtherPatches()));
        panel.setPatchReminder(Boolean.parseBoolean(configManager.getConfiguration(CONFIG_GROUP, "flowerReminder")), value -> {
            configManager.setConfiguration(CONFIG_GROUP, "flowerReminder", value);
            clientThread.invokeLater(() -> patchReminderOverlay.setEnabled(value));
        });
        patchReminderOverlay.setEnabled(Boolean.parseBoolean(configManager.getConfiguration(CONFIG_GROUP, "flowerReminder")));
        overlayManager.add(patchReminderOverlay);
        panel.setHighlightHandler(supplyOverlay::setMissing);
        panel.setSuggestedHighlightHandler(supplyOverlay::setSuggested);
        panel.setSuggestExtrasPreference(!"false".equalsIgnoreCase(configManager.getConfiguration(CONFIG_GROUP, "suggestExtras")),
            value -> configManager.setConfiguration(CONFIG_GROUP, "suggestExtras", value));
        overlayManager.add(supplyOverlay);
        panel.setTravelHandler(this::addTravelOpportunity);
        panel.setTravelScanHandler(() -> clientThread.invokeLater(this::scanTravelRoutes));
        panel.updateTravel(java.util.Collections.emptyList());
        navButton = NavigationButton.builder()
            .tooltip("Farmer's Advice")
            .icon(ImageUtil.loadImageResource(getClass(), "/skill_icons/farming.png"))
            .priority(8).panel(panel).build();
        toolbar.addNavigation(navButton);
        clientThread.invokeLater(() -> {
            if (running && client.getGameState() == GameState.LOGGED_IN)
            {
                ItemContainer carried = client.getItemContainer(InventoryID.INV);
                if (carried != null) scanInventory(carried);
                Widget bankWidget = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
                ItemContainer container = client.getItemContainer(InventoryID.BANK);
                if (bankWidget != null && !bankWidget.isHidden() && container != null)
                    scanBank(container);
                else
                    refreshPanel();
                refreshPatchStates();
            }
            return true;
        });
    }

    @Override protected void shutDown()
    {
        running = false;
        cancelPendingRoute();
        cancelAlsoClear();
        activeAlso = null; activeAlsoTarget = null;
        cancelAdvice();
        cancelTravelRoutes();
        toolbar.removeNavigation(navButton);
        overlayManager.remove(supplyOverlay);
        overlayManager.remove(patchReminderOverlay); patchReminderOverlay.clear();
        supplyOverlay.setMissing(java.util.Collections.emptySet());
        supplyOverlay.setSuggested(java.util.Collections.emptySet());
        storageOpen = null;
        adviceBankOpen = adviceVaultOpen = nearbyBankFresh = nearbyVaultFresh = false;
        lastTrackedPosition = null; trackedPositionTicks = 0;
        bank.clear();
        inventory.clear();
        vault.clear(); vaultSeen = false; vaultWasOpen = false;
        clearTravelEvidence();
        bankSeen = false;
        inventorySeen = false;
        panel = null;
        otherPanel = null;
        navButton = null;
        patchStates.clear();
        alertedPatches.clear();
        farmStates.clear();
        alertedFarmPatches.clear();
        patchProfile = null;
        travelUnlockSnapshot = null;
        travelSuppliesSnapshot = null;
    }

    @Subscribe public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() != GameState.LOGGED_IN) patchReminderOverlay.clear();
        if (event.getGameState() == GameState.LOGIN_SCREEN)
        {
            patchReminderOverlay.clear();
            bank.clear();
            inventory.clear();
            vault.clear(); vaultSeen = false; vaultWasOpen = false;
            clearTravelEvidence();
            cancelTravelRoutes();
            travelUnlockSnapshot = null;
            travelSuppliesSnapshot = null;
            bankSeen = false;
            inventorySeen = false;
            cancelPendingRoute();
            cancelAlsoClear(); activeAlso = null; activeAlsoTarget = null;
            cancelAdvice();
            if (panel != null) { panel.routeStatus("Log in and request a route."); panel.clearTravelUpdate(); panel.updateTrackedPatches(java.util.Collections.emptyList()); panel.setStorageOpen(false); }
            storageOpen = null;
            adviceBankOpen = adviceVaultOpen = nearbyBankFresh = nearbyVaultFresh = false;
            lastTrackedPosition = null; trackedPositionTicks = 0;
            refreshPanel();
            patchProfile = null;
            patchStates.clear();
            alertedPatches.clear();
            farmStates.clear();
            alertedFarmPatches.clear();
            if (otherPanel != null) otherPanel.update(false, 0, java.util.Collections.emptyMap(), farmStates);
            if (panel != null)
            {
                Map<TreePatch, TreePatchStatus> unknown = new EnumMap<>(TreePatch.class);
                for (TreePatch patch : TreePatch.values()) unknown.put(patch, TreePatchStatus.unknown());
                panel.updatePatchStates(unknown, clock.instant().getEpochSecond());
            }
        }
    }

    @Subscribe public void onMenuOptionClicked(net.runelite.api.events.MenuOptionClicked event)
    { patchReminderOverlay.clicked(event, System.currentTimeMillis()); }

    @Subscribe public void onChatMessage(net.runelite.api.events.ChatMessage event)
    {
        if (event.getType() == net.runelite.api.ChatMessageType.GAMEMESSAGE || event.getType() == net.runelite.api.ChatMessageType.SPAM)
            patchReminderOverlay.message(event.getMessage(), System.currentTimeMillis());
    }

    @Subscribe public void onItemContainerChanged(ItemContainerChanged event)
    {
        if (event.getItemContainer() == null) return;
        if (event.getContainerId() == InventoryID.BANK) scanBank(event.getItemContainer());
        else if (event.getContainerId() == InventoryID.SEED_VAULT && isVaultOpen()) scanVault(event.getItemContainer());
        else if (event.getContainerId() == InventoryID.INV) scanInventory(event.getItemContainer());
        else if (event.getContainerId() == InventoryID.WORN)
        {
            if (syncTravelProfile()) recordTravel(event.getItemContainer(), travelWorn, false);
            refreshTravel();
        }
    }

    @Subscribe public void onStatChanged(StatChanged event)
    {
        if (event.getSkill() == Skill.FARMING) refreshPanel();
        else if (event.getSkill() == Skill.MAGIC && running) { adviceKey = null; refreshAdvice(); }
    }

    @Subscribe public void onGameTick(GameTick event)
    {
        if (client.getGameState() != GameState.LOGGED_IN) return;
        Widget bankUi = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
        Widget vaultUi = client.getWidget(InterfaceID.SeedVault.UNIVERSE);
        boolean bankOpen = bankUi != null && !bankUi.isHidden();
        boolean vaultVisible = vaultUi != null && !vaultUi.isHidden();
        boolean storageChanged = bankOpen != adviceBankOpen || vaultVisible != adviceVaultOpen;
        adviceBankOpen = bankOpen;
        adviceVaultOpen = vaultVisible;
        if (!bankOpen) nearbyBankFresh = false;
        if (!vaultVisible) nearbyVaultFresh = false;
        boolean open = bankOpen || vaultVisible;
        if (!java.util.Objects.equals(storageOpen, open)) { storageOpen = open; if (panel != null) panel.setStorageOpen(open); }
        boolean vaultOpen = isVaultOpen();
        if (vaultOpen && (!vaultWasOpen || !vaultSeen)) {
            ItemContainer contents = client.getItemContainer(InventoryID.SEED_VAULT);
            if (contents != null) scanVault(contents);
        }
        vaultWasOpen = vaultOpen;
        String before = travelProfile;
        boolean profileReady = syncTravelProfile();
        if (profileReady && !java.util.Objects.equals(before, travelProfile))
        { travelUnlockSnapshot = null; travelSuppliesSnapshot = null; }
        if (profileReady) checkTravelUnlocks();
        if (!profileReady && before != null) refreshTravel();
        // A bank event may have arrived before the profile was available, including
        // when a later inventory event resolves the profile before this tick.
        if (profileReady && bankOpen && !nearbyBankFresh)
        {
            ItemContainer openBank = client.getItemContainer(InventoryID.BANK);
            if (openBank != null) scanBank(openBank);
        }
        if (profileReady && !java.util.Objects.equals(before, travelProfile))
        {
            if (before != null) refreshPanel();
            else refreshTravel();
        }
        if (!inventorySeen)
        {
            ItemContainer carried = client.getItemContainer(InventoryID.INV);
            if (carried != null) scanInventory(carried);
        }
        if (storageChanged && panel != null) refreshAdvice();
        if (++trackedPositionTicks >= 5) {
            trackedPositionTicks = 0;
            WorldPoint position = client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation();
            if (position != null && !position.equals(lastTrackedPosition)) {
                lastTrackedPosition = position;
                if (panel != null) refreshAdvice();
            }
        }
        if (++adviceRecheckTicks >= 120 && adviceQuery == null)
        {
            adviceRecheckTicks = 0;
            adviceKey = null;
        }
        if (++patchRefreshTicks >= 25)
        {
            patchRefreshTicks = 0;
            refreshPatchStates();
        }
    }

    private void checkTravelUnlocks()
    {
        int magic = client.getRealSkillLevel(Skill.MAGIC), farming = client.getRealSkillLevel(Skill.FARMING);
        int magicTier = magic >= 45 ? 4 : magic >= 37 ? 3 : magic >= 31 ? 2 : magic >= 25 ? 1 : 0;
        int farmingTier = farming >= 85 ? 3 : farming >= 65 ? 2 : farming >= 45 ? 1 : 0;
        String snapshot = travelProfile + ":" + magicTier + ":" + farmingTier + ":" + client.getVarbitValue(4070)
            + ":" + (client.getVarbitValue(4480) == 1) + ":"
            + (client.getVarbitValue(net.runelite.api.gameval.VarbitID.FAIRY2_QUEENCURE_QUEST) > 39);
        List<TravelOpportunity> observed = TravelOpportunity.find(travelProfile, client.getRealSkillLevel(Skill.FARMING),
            travelWorn, travelInventory, travelBank);
        snapshot += ":" + observed.stream().anyMatch(o -> "ardougne".equals(o.id))
            + ":" + observed.stream().anyMatch(o -> "guild".equals(o.id));
        StringBuilder supplies = new StringBuilder();
        for (int rune : new int[] {556, 554, 557, 555, 563})
            supplies.append(':').append(Math.min(5, travelInventory.getOrDefault(rune, 0)))
                .append(':').append(Math.min(5, travelBank.getOrDefault(rune, 0)));
        boolean unlockChanged = travelUnlockSnapshot != null && !travelUnlockSnapshot.equals(snapshot);
        boolean suppliesChanged = travelSuppliesSnapshot != null && !travelSuppliesSnapshot.contentEquals(supplies);
        if (unlockChanged)
        {
            cancelTravelRoutes();
            refreshTravel();
            if (panel != null) panel.travelUnlockChanged();
        }
        else if (suppliesChanged && travelRouteProfile != null)
        {
            cancelTravelRoutes();
            refreshTravel();
            if (panel != null) panel.travelScanStatus("Rune supplies changed. Scan again to refresh.");
        }
        travelUnlockSnapshot = snapshot;
        travelSuppliesSnapshot = supplies.toString();
    }

    private void refreshPatchStates()
    {
        if (!running || panel == null || client.getGameState() != GameState.LOGGED_IN) return;
        String profile = configManager.getRSProfileKey();
        if (profile == null) return;
        if (!profile.equals(patchProfile))
        {
            patchStates.clear();
            alertedPatches.clear();
            farmStates.clear();
            alertedFarmPatches.clear();
            patchProfile = profile;
        }
        long now = clock.instant().getEpochSecond();
        Set<WorldType> worldTypes = client.getWorldType();
        boolean estimateAllowed = worldTypes != null
            && !(worldTypes.contains(WorldType.SEASONAL) && !worldTypes.contains(WorldType.DEADMAN));
        Map<TreePatch, TreePatchStatus> updated = new EnumMap<>(TreePatch.class);
        for (TreePatch patch : TreePatch.values())
        {
            TreePatchStatus previous = patchStates.get(patch);
            TreePatchStatus status = TreePatchStatus.read(
                configManager.getRSProfileConfiguration("timetracking", patch.trackingKey()), now, estimateAllowed, previous);
            if (previous != null && (!previous.crop.equals(status.crop)
                || status.state == TreePatchStatus.State.EMPTY || status.state == TreePatchStatus.State.WEEDS
                || status.state == TreePatchStatus.State.CHECKED || status.state == TreePatchStatus.State.DEAD))
                alertedPatches.remove(patch);
            if (previous != null && previous.state == TreePatchStatus.State.GROWING
                && previous.crop.equals(status.crop)
                && !alertedPatches.contains(patch)
                && (status.state == TreePatchStatus.State.MAY_BE_READY || status.state == TreePatchStatus.State.READY))
            {
                notifier.notify("Farmer's Advice: " + patch.label + " " + status.crop + " may be ready. Check the patch.");
                alertedPatches.add(patch);
            }
            updated.put(patch, status);
        }
        patchStates.clear();
        patchStates.putAll(updated);
        panel.updatePatchStates(updated, now);
        Map<String, FarmObservation> nextFarmStates = new HashMap<>();
        for (FarmPatch patch : allFarmPatches)
        {
            FarmObservation previous = farmStates.get(patch.id);
            FarmObservation current = FarmObservation.read(patch.type.implementation,
                configManager.getRSProfileConfiguration("timetracking", patch.trackingKey()), now, estimateAllowed, previous);
            if (previous != null && (!previous.crop.equals(current.crop)
                || current.state == FarmObservation.State.EMPTY || current.state == FarmObservation.State.WEEDS
                || current.state == FarmObservation.State.DEAD)) alertedFarmPatches.remove(patch.id);
            if (previous != null && previous.state == FarmObservation.State.GROWING
                && previous.crop.equals(current.crop) && !alertedFarmPatches.contains(patch.id)
                && (current.state == FarmObservation.State.MAY_BE_READY || current.state == FarmObservation.State.READY
                    || current.state == FarmObservation.State.MATURE))
            {
                notifier.notify("Farmer's Advice: " + patch.label + " " + current.crop + " may be ready. Check the patch.");
                alertedFarmPatches.add(patch.id);
            }
            nextFarmStates.put(patch.id, current);
        }
        farmStates.clear(); farmStates.putAll(nextFarmStates);
        if (otherPanel != null) otherPanel.update(bankSeen || inventorySeen || vaultSeen, client.getRealSkillLevel(Skill.FARMING),
            Holdings.combined(bank, inventory, vault), farmStates);
        refreshAdvice();
    }

    private void toggleAlsoRoute(WorldPoint point)
    {
        clientThread.invokeLater(() -> {
            if (!running || panel == null) return;
            cancelAlsoClear();
            if (point.equals(pendingAlso) && pendingAlsoToggle)
            {
                cancelPendingRoute();
                panel.resetAlsoRoute("Route request cancelled.");
            }
            else if (point.equals(activeAlso))
            {
                cancelPendingRoute();
                String id = "farmers-advice-clear-" + UUID.randomUUID();
                clearTargetQuery = id;
                clearTargetTimeout = executor.schedule(() -> clientThread.invokeLater(() -> {
                    if (running && id.equals(clearTargetQuery))
                    {
                        cancelAlsoClear(); activeAlso = null; activeAlsoTarget = null;
                        if (panel != null) panel.resetAlsoRoute("Could not check the current route. Clear it in Shortest Path.");
                    }
                }), 5, TimeUnit.SECONDS);
                eventBus.post(ShortestPathProtocol.getTarget(id));
            }
            else requestAlsoRouteOnClient(point, true);
        });
    }

    private void requestAlsoRoute(WorldPoint point)
    {
        clientThread.invokeLater(() -> requestAlsoRouteOnClient(point, false));
    }

    private void requestAlsoRouteOnClient(WorldPoint point, boolean toggle)
    {
            if (!running || panel == null) return;
            cancelAlsoClear();
            cancelPendingRoute();
            if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
            {
                if (toggle) panel.resetAlsoRoute("Log in before requesting a route.");
                else panel.alsoRouteStatus(point, "Log in before requesting a route.");
                return;
            }
            pendingAlso = point;
            pendingAlsoToggle = toggle;
            pendingTargets = java.util.Collections.singleton(point);
            String id = "farmers-advice-also-" + UUID.randomUUID();
            pendingRoute = id;
            routeTimeout = executor.schedule(() -> clientThread.invokeLater(() -> {
                if (running && id.equals(pendingRoute))
                {
                    cancelPendingRoute();
                    if (panel != null) {
                        if (toggle) panel.resetAlsoRoute("No response. Enable Shortest Path and try again.");
                        else panel.alsoRouteStatus(point, "No response. Enable Shortest Path and try again.");
                    }
                }
            }), 20, TimeUnit.SECONDS);
            eventBus.post(ShortestPathProtocol.query(id, pendingTargets));
    }

    private void requestHigherXpRoute()
    {
        clientThread.invokeLater(() -> {
            if (!running || panel == null || higherXpPlan == null) return;
            AdvicePlan plan = higherXpPlan;
            cancelAlsoClear(); cancelPendingRoute();
            pendingHigherXp = true; pendingHigherPlan = plan;
            pendingTargets = new HashSet<>(plan.destinations.keySet());
            String id = "farmers-advice-higher-" + UUID.randomUUID(); pendingRoute = id;
            routeTimeout = executor.schedule(() -> clientThread.invokeLater(() -> {
                if (running && id.equals(pendingRoute)) {
                    cancelPendingRoute();
                    if (panel != null) panel.higherXpStatus("No response. Enable Shortest Path and try again.");
                }
            }), 20, TimeUnit.SECONDS);
            eventBus.post(ShortestPathProtocol.query(id, pendingTargets));
        });
    }

    private void requestFarmRoute(List<FarmPatch> selection)
    {
        List<FarmPatch> snapshot = new java.util.ArrayList<>(selection);
        clientThread.invokeLater(() -> {
            if (!running || otherPanel == null) return;
            cancelAlsoClear();
            cancelPendingRoute();
            if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
            {
                otherPanel.routeStatus("Log in before requesting a route."); return;
            }
            Map<WorldPoint, FarmPatch> destinations = new LinkedHashMap<>();
            for (FarmPatch patch : snapshot) if (patch.point != null && patch.allowedAtLevel(client.getRealSkillLevel(Skill.FARMING))) destinations.putIfAbsent(patch.point, patch);
            if (destinations.isEmpty())
            {
                otherPanel.routeStatus("Enable at least one mapped location you can access."); return;
            }
            pendingFarmTargets = destinations;
            pendingTargets = new HashSet<>(destinations.keySet());
            String id = "farmers-advice-" + UUID.randomUUID(); pendingRoute = id;
            otherPanel.routeStatus("Asking Shortest Path for the closest enabled patch…");
            routeTimeout = executor.schedule(() -> clientThread.invokeLater(() -> {
                if (running && id.equals(pendingRoute))
                {
                    cancelPendingRoute();
                    if (otherPanel != null) otherPanel.routeStatus("No response. Enable Shortest Path and try again.");
                }
            }), 20, TimeUnit.SECONDS);
            eventBus.post(ShortestPathProtocol.query(id, pendingTargets));
        });
    }


    private void requestRoute(Set<TreePatch> selected)
    {
        // Copy on the Swing thread; all request and result state belongs to the client thread.
        Set<TreePatch> snapshot = EnumSet.noneOf(TreePatch.class);
        snapshot.addAll(selected);
        clientThread.invokeLater(() -> {
            if (!running || panel == null) return;
            cancelAlsoClear();
            cancelPendingRoute();
            if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
            {
                panel.routeStatus("Log in before requesting a route.");
                return;
            }
            Set<WorldPoint> targets = TreePatch.plantingCandidates(snapshot, client.getRealSkillLevel(Skill.FARMING), patchStates);
            if (targets.isEmpty())
            {
                panel.routeStatus("No eligible tree patches. Occupied patches are skipped. Previous route remains.");
                return;
            }
            pendingTargets = targets;
            String id = "farmers-advice-" + UUID.randomUUID();
            pendingRoute = id;
            panel.routeStatus("Finding the closest enabled unoccupied patch…");
            routeTimeout = executor.schedule(() -> clientThread.invokeLater(() -> {
                if (running && id.equals(pendingRoute))
                {
                    cancelPendingRoute();
                    if (panel != null) panel.routeStatus("No response. Install or enable Shortest Path, then try again.");
                }
            }), 20, TimeUnit.SECONDS);
            eventBus.post(ShortestPathProtocol.query(id, targets));
        });
    }

    @Subscribe public void onPluginMessage(PluginMessage message)
    {
        if (!"shortestpath".equals(message.getNamespace()) || message.getData() == null) return;
        if ("currentTarget".equals(message.getName()))
        {
            clientThread.invokeLater(() -> {
                if (!running || clearTargetQuery == null || !clearTargetQuery.equals(message.getData().get("id"))) return;
                boolean matches = activeAlsoTarget != null && ShortestPathProtocol.isCurrentTarget(message, clearTargetQuery, activeAlsoTarget);
                cancelAlsoClear(); activeAlso = null; activeAlsoTarget = null;
                if (matches) eventBus.post(ShortestPathProtocol.clear());
                if (panel != null) panel.resetAlsoRoute(matches ? "Route stopped." : "The displayed route has changed; it was left in place.");
            });
            return;
        }
        if (!"result".equals(message.getName())) return;
        Map<String, Object> result = message.getData();
        clientThread.invokeLater(() -> {
            if (!running) return;
            if (travelRouteQuery != null && travelRouteQuery.equals(result.get("id")))
            {
                handleTravelRouteResult(message);
                return;
            }
            if (adviceQuery != null && adviceQuery.equals(result.get("id")))
            {
                handleAdviceResult(message);
                return;
            }
            if (pendingRoute == null || !pendingRoute.equals(result.get("id"))) return;
            WorldPoint target = ShortestPathProtocol.selectedTarget(message, pendingRoute, pendingTargets);
            if (target == null)
            {
                String failure = ShortestPathProtocol.failureDescription(message, pendingTargets);
                boolean isFarmRoute = pendingFarmTargets != null;
                WorldPoint also = pendingAlso;
                boolean toggle = pendingAlsoToggle;
                boolean higher = pendingHigherXp;
                cancelPendingRoute();
                if (higher && panel != null) panel.higherXpStatus(failure);
                else if (also != null && panel != null) { if (toggle) panel.resetAlsoRoute(failure); else panel.alsoRouteStatus(also, failure); }
                else if (isFarmRoute && otherPanel != null) otherPanel.routeStatus(failure);
                else if (panel != null) panel.routeStatus(failure);
                return;
            }
            WorldPoint reachable = (WorldPoint) result.get("target");
            FarmPatch farmPatch = pendingFarmTargets == null ? null : pendingFarmTargets.get(target);
            TreePatch patch = farmPatch == null ? TreePatch.at(target) : null;
            WorldPoint also = pendingAlso;
            boolean toggle = pendingAlsoToggle;
            boolean higher = pendingHigherXp;
            AdvicePlan higherPlan = pendingHigherPlan;
            cancelPendingRoute();
            cancelAlsoClear();
            activeAlso = toggle ? also : null; activeAlsoTarget = toggle ? reachable : null;
            if (!toggle && panel != null) panel.resetAlsoRoute(" ");
            eventBus.post(ShortestPathProtocol.path(reachable));
            if (higher && panel != null) {
                PlantingSupplies supplies = PlantingSupplies.forCrop(higherPlan.crop, inventory.getOrDefault(higherPlan.crop.itemId, 0), inventorySeen,
                    bank.getOrDefault(higherPlan.crop.itemId, 0), bankSeen, vault.getOrDefault(higherPlan.crop.itemId, 0), vaultSeen, true);
                panel.higherXpStatus("Route to " + higherPlan.destinations.get(target) + ". " + supplies.instruction);
            }
            else if (also != null && panel != null) panel.alsoRouteStatus(also, "Route shown. Check the patch on arrival.");
            else if (farmPatch != null && otherPanel != null) otherPanel.routeStatus("Route requested: " + farmPatch.label + ". Check access and patch status.");
            else if (panel != null && patch != null) panel.routeStatus("Route requested: " + patch.label + ". Check patch status.");
        });
    }

    private void cancelPendingRoute()
    {
        pendingRoute = null;
        pendingAlso = null;
        pendingAlsoToggle = false;
        pendingHigherXp = false; pendingHigherPlan = null;
        pendingTargets = null;
        pendingFarmTargets = null;
        if (routeTimeout != null) routeTimeout.cancel(false);
        routeTimeout = null;
    }

    private void cancelAlsoClear()
    {
        clearTargetQuery = null;
        if (clearTargetTimeout != null) clearTargetTimeout.cancel(false);
        clearTargetTimeout = null;
    }

    private void setTreeChoice(TreePatch patch, Boolean selected)
    {
        configManager.setConfiguration(CONFIG_GROUP, "patch_" + patch.name(), selected);
        clientThread.invokeLater(() -> {
            cancelPendingRoute();
            if (running && panel != null) panel.routeStatus("Patch choices changed. Request a new route; the previous line remains.");
            refreshAdvice();
        });
    }

    private void clearTravelEvidence()
    {
        travelProfile = null;
        travelEvidence.clear();
    }

    private boolean syncTravelProfile()
    {
        if (client.getGameState() != GameState.LOGGED_IN) return false;
        String profile = configManager.getRSProfileKey();
        if (profile == null)
        {
            if (travelProfile != null) clearCharacterSnapshots();
            clearTravelEvidence();
            return false;
        }
        if (!profile.equals(travelProfile))
        {
            if (travelProfile != null) clearCharacterSnapshots();
            travelEvidence.selectProfile(profile);
            travelProfile = profile;
            ItemContainer inv = client.getItemContainer(InventoryID.INV);
            ItemContainer worn = client.getItemContainer(InventoryID.WORN);
            if (inv != null) recordTravel(inv, travelInventory, false);
            if (worn != null) recordTravel(worn, travelWorn, false);
            Widget widget = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
            ItemContainer openBank = client.getItemContainer(InventoryID.BANK);
            if (widget != null && !widget.isHidden() && openBank != null) recordTravel(openBank, travelBank, true);
        }
        return true;
    }

    /** Never retain account-specific observations while changing or losing the active profile. */
    private void clearCharacterSnapshots()
    {
        patchReminderOverlay.clear();
        bank.clear(); inventory.clear(); vault.clear();
        bankSeen = false; inventorySeen = false; vaultSeen = false; vaultWasOpen = false;
        nearbyBankFresh = nearbyVaultFresh = false;
        patchStates.clear(); farmStates.clear(); alertedPatches.clear(); alertedFarmPatches.clear(); patchProfile = null;
        cancelPendingRoute(); cancelAlsoClear(); activeAlso = null; activeAlsoTarget = null;
        cancelAdvice(); higherXpPlan = null; cancelTravelRoutes();
        travelUnlockSnapshot = null; travelSuppliesSnapshot = null;
        lastTrackedPosition = null; trackedPositionTicks = 0;
        if (otherPanel != null) otherPanel.update(false, 0, java.util.Collections.emptyMap(), java.util.Collections.emptyMap());
        if (panel != null)
        {
            panel.update(false, false, false, false, 0, 0, 0, null); panel.updateVaultStatus(false);
            panel.updateTravel(java.util.Collections.emptyList()); panel.clearTravelUpdate();
            panel.resetAlsoRoute(" "); panel.updateTrackedPatches(java.util.Collections.emptyList());
            panel.updateAlso("Visit patches to refresh advice.", null);
            panel.updateHigherXp(null); panel.clearRun();
            panel.updateHome("Waiting for character", "Waiting for character data before making recommendations.", "", "", false);
            Map<TreePatch, TreePatchStatus> unknown = new EnumMap<>(TreePatch.class);
            for (TreePatch patch : TreePatch.values()) unknown.put(patch, TreePatchStatus.unknown());
            panel.updatePatchStates(unknown, clock.instant().getEpochSecond());
        }
    }

    private void recordTravel(ItemContainer container, Map<Integer, Integer> target, boolean fromBank)
    {
        target.clear();
        target.putAll(BankScanner.scan(container.getItems(), id -> {
            net.runelite.api.ItemComposition item = itemManager.getItemComposition(id);
            return item.getPlaceholderTemplateId() != -1 || (!fromBank && item.getNote() != -1);
        }, id -> {
            net.runelite.api.ItemComposition item = itemManager.getItemComposition(id);
            return fromBank && item.getNote() != -1 ? item.getLinkedNoteId() : id;
        }));
    }

    private void refreshTravel()
    {
        if (panel == null) return;
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            panel.updateTravel(java.util.Collections.emptyList());
            return;
        }
        List<TravelOpportunity> options = new java.util.ArrayList<>();
        if (travelProfile != null && travelProfile.equals(travelRouteProfile)) options.addAll(routeOpportunities);
        panel.updateTravel(options);
    }

    private void addTravelOpportunity(TravelOpportunity selected)
    {
        clientThread.invokeLater(() -> {
            if (!running || client.getGameState() != GameState.LOGGED_IN || travelProfile == null || !travelProfile.equals(selected.profile)
                || !travelProfile.equals(configManager.getRSProfileKey())) return;
            TravelOpportunity current = null;
            if (travelProfile.equals(travelRouteProfile)
                && System.nanoTime() - travelRouteStarted < TimeUnit.MINUTES.toNanos(30))
                current = routeOpportunities.stream().filter(o -> o.id.equals(selected.id)).findFirst().orElse(null);
            if (current == null)
            {
                if (panel != null) panel.travelScanStatus("Suggestion expired. Find convenient farms again.");
                return;
            }
            final TravelOpportunity accepted = current;
            javax.swing.SwingUtilities.invokeLater(() -> {
                if (!running || panel == null || otherPanel == null || !accepted.profile.equals(travelProfile)) return;
                int added = panel.addTravelPatches(accepted, id -> configManager.getConfiguration(CONFIG_GROUP,
                    id.startsWith("TREE_") ? "patch_" + id.substring(5) : "other_" + id) == null,
                    configManager.getConfiguration(CONFIG_GROUP, "patch_GUILD") == null, this::setTreeChoice, otherPanel);
                panel.travelActionStatus(accepted.id, added);
            });
        });
    }

    private void cancelTravelRoutes()
    {
        travelRouteQuery = null;
        travelRouteProfile = null;
        routeOpportunities.clear();
        arrivalChecks = java.util.Collections.emptyList();
        arrivalMatches.clear();
        arrivalUnknown = 0;
        arrivalUnverified.clear();
        if (travelRouteTimeout != null) travelRouteTimeout.cancel(false);
        travelRouteTimeout = null;
    }

    private void scanTravelRoutes()
    {
        cancelTravelRoutes();
        if (!running || panel == null || client.getGameState() != GameState.LOGGED_IN || !syncTravelProfile())
        {
            if (panel != null) panel.travelScanStatus("Log in before checking travel.");
            return;
        }
        travelRouteProfile = travelProfile;
        travelRouteStarted = System.nanoTime();
        travelRouteIndex = 0;
        arrivalWalkLimit = maxWalkTiles();
        List<TravelOpportunity> observed = TravelOpportunity.find(travelProfile, client.getRealSkillLevel(Skill.FARMING),
            travelWorn, travelInventory, travelBank);
        boolean cloak = observed.stream().anyMatch(o -> "ardougne".equals(o.id));
        boolean necklace = observed.stream().anyMatch(o -> "guild".equals(o.id));
        List<ArrivalPatchPlanner.Arrival> arrivals = ArrivalPatchPlanner.arrivals(client.getRealSkillLevel(Skill.MAGIC),
            client.getVarbitValue(4070), client.getVarbitValue(4480) == 1,
            client.getVarbitValue(net.runelite.api.gameval.VarbitID.FAIRY2_QUEENCURE_QUEST) > 39,
            cloak, necklace, client.getRealSkillLevel(Skill.FARMING), travelInventory, travelBank);
        arrivalChecks = ArrivalPatchPlanner.checks(arrivals, client.getRealSkillLevel(Skill.FARMING), arrivalWalkLimit, allFarmPatches);
        refreshTravel();
        nextTravelRoute();
    }

    private void nextTravelRoute()
    {
        if (!running || panel == null || client.getGameState() != GameState.LOGGED_IN
            || travelRouteProfile == null || !travelRouteProfile.equals(configManager.getRSProfileKey()))
        {
            cancelTravelRoutes();
            refreshTravel();
            return;
        }
        if (travelRouteIndex >= arrivalChecks.size())
        {
            travelRouteQuery = null;
            travelRouteStarted = System.nanoTime();
            arrivalMatches.forEach((arrival, patches) -> routeOpportunities.add(TravelOpportunity.arrival(travelRouteProfile, arrival, patches)));
            String unknownSummary = "";
            if (arrivalUnknown > 0)
            {
                java.util.List<String> samples = new java.util.ArrayList<>(arrivalUnverified);
                int shown = Math.min(3, samples.size());
                unknownSummary = "<br>Could not verify " + arrivalUnknown + " routes; check manually: "
                    + String.join("; ", samples.subList(0, shown)) + (samples.size() > shown ? "; and more." : ".");
            }
            panel.travelScanStatus((routeOpportunities.isEmpty() ? "No verified nearby walks." : "Review the nearby patches below.")
                + unknownSummary + "<br>More travel options will be added later.");
            refreshTravel();
            return;
        }
        ArrivalPatchPlanner.Check check = arrivalChecks.get(travelRouteIndex);
        String id = "farmers-advice-travel-" + UUID.randomUUID();
        travelRouteQuery = id;
        panel.travelScanStatus("Checking " + check.arrival.label + " (" + (travelRouteIndex + 1) + "/" + arrivalChecks.size() + ")…");
        travelRouteTimeout = executor.schedule(() -> clientThread.invokeLater(() -> {
            if (running && id.equals(travelRouteQuery))
            {
                cancelTravelRoutes();
                refreshTravel();
                if (panel != null) panel.travelScanStatus("No response. Enable Shortest Path and try again.");
            }
        }), 20, TimeUnit.SECONDS);
        eventBus.post(ShortestPathProtocol.queryFrom(id, check.arrival.point, java.util.Collections.singleton(check.target)));
    }

    private void handleTravelRouteResult(PluginMessage message)
    {
        if (client.getGameState() != GameState.LOGGED_IN || travelRouteProfile == null
            || !travelRouteProfile.equals(configManager.getRSProfileKey()))
        {
            cancelTravelRoutes();
            refreshTravel();
            return;
        }
        if (travelRouteTimeout != null) travelRouteTimeout.cancel(false);
        travelRouteTimeout = null;
        Object reason = message.getData().get("reason");
        if ("CANCELLED".equals(reason) || "BACKEND_FAILURE".equals(reason) || "ERROR".equals(reason) || "SHUTDOWN".equals(reason))
        {
            cancelTravelRoutes();
            refreshTravel();
            panel.travelScanStatus("Route check interrupted. Try again when Shortest Path is ready.");
            return;
        }
        ArrivalPatchPlanner.Check check = arrivalChecks.get(travelRouteIndex++);
        ArrivalPatchPlanner.Verdict verdict = ArrivalPatchPlanner.verdict(check, travelRouteQuery, message, arrivalWalkLimit);
        if (verdict == ArrivalPatchPlanner.Verdict.WITHIN)
            arrivalMatches.computeIfAbsent(check.arrival, ignored -> new java.util.LinkedHashSet<>()).addAll(check.patches);
        else if (verdict == ArrivalPatchPlanner.Verdict.UNKNOWN)
        {
            arrivalUnknown++;
            arrivalUnverified.add(check.arrival.label + " to " + ArrivalPatchPlanner.patchNames(check.patches));
        }
        nextTravelRoute();
    }

    private boolean isVaultOpen()
    {
        Widget ui = client.getWidget(InterfaceID.SeedVault.UNIVERSE);
        return ui != null && !ui.isHidden();
    }

    private void scanVault(ItemContainer container)
    {
        if (!syncTravelProfile()) return;
        Map<Integer, Integer> snapshot = BankScanner.scan(container.getItems(),
            id -> itemManager.getItemComposition(id).getPlaceholderTemplateId() != -1,
            itemManager::canonicalize);
        boolean becameFresh = !nearbyVaultFresh && isVaultOpen();
        nearbyVaultFresh = isVaultOpen();
        if (vaultSeen && vault.equals(snapshot)) { if (becameFresh) refreshPanel(); return; }
        vault.clear(); vault.putAll(snapshot); vaultSeen = true;
        refreshPanel();
    }

    private void scanBank(ItemContainer container)
    {
        if (!syncTravelProfile()) return;
        bank.clear();
        bank.putAll(BankScanner.scan(container.getItems(),
            id -> itemManager.getItemComposition(id).getPlaceholderTemplateId() != -1,
            itemManager::canonicalize));
        bankSeen = true;
        Widget bankUi = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
        nearbyBankFresh = bankUi != null && !bankUi.isHidden();
        recordTravel(container, travelBank, true);
        refreshPanel();
    }

    private void scanInventory(ItemContainer container)
    {
        if (!syncTravelProfile()) return;
        Map<Integer, Integer> nextInventory = Holdings.inventory(container.getItems(),
            id -> itemManager.getItemComposition(id).getNote() != -1
                || itemManager.getItemComposition(id).getPlaceholderTemplateId() != -1,
            itemManager::canonicalize);
        // A transfer through inventory can make the other storage snapshot stale.
        Widget bankUi = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
        Holdings.Invalidate stale = Holdings.staleStorage(inventorySeen, inventory, nextInventory,
            isVaultOpen(), bankUi != null && !bankUi.isHidden());
        if (stale == Holdings.Invalidate.BANK) { bank.clear(); bankSeen = false; }
        else if (stale == Holdings.Invalidate.VAULT) { vault.clear(); vaultSeen = false; }
        inventory.clear(); inventory.putAll(nextInventory);
        inventorySeen = true;
        recordTravel(container, travelInventory, false);
        refreshPanel();
    }

    private void refreshPanel()
    {
        if (panel == null) return;
        int level = client.getGameState() == GameState.LOGGED_IN ? client.getRealSkillLevel(Skill.FARMING) : 0;
        Map<Integer, Integer> available = Holdings.combined(bank, inventory, vault);
        boolean seen = bankSeen || inventorySeen || vaultSeen;
        int oak = available.getOrDefault(CropRecommendation.TREES.get(0).itemId, 0);
        int willow = available.getOrDefault(CropRecommendation.TREES.get(1).itemId, 0);
        CropRecommendation best = seen ? CropRecommendation.best(level, available) : null;
        panel.update(seen, inventorySeen, bankSeen, vaultSeen, level, oak, willow, best);
        panel.updateVaultStatus(vaultSeen);
        refreshTravel();
        if (otherPanel != null) otherPanel.update(seen, level, available, farmStates);
        refreshAdvice();
    }

    private void refreshAdvice()
    {
        if (!running || panel == null) return;
        if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null || (!bankSeen && !inventorySeen && !vaultSeen))
        {
            cancelAdvice();
            panel.updateHome("Open your bank", "Open your bank or check your inventory for planting advice.", "", "", false);
            panel.updateAlso("Open your bank and visit patches to refresh advice.", null);
            panel.clearRun(); panel.updateHigherXp(null); higherXpPlan = null;
            return;
        }
        int level = client.getRealSkillLevel(Skill.FARMING);
        Set<TreePatch> trees = enabledTrees();
        Set<String> other = enabledOtherPatches();
        updateAlsoAdvice(trees, other);
        updateTrackedPatches(trees, other);
        Map<Integer, Integer> available = Holdings.combined(bank, inventory, vault);
        AdvicePlan highest = AdvicePlan.choose(level, available, trees, other, patchStates, farmStates, allFarmPatches);
        WorldPoint player = client.getLocalPlayer().getWorldLocation();
        if (player == null) {
            cancelAdvice(); higherXpPlan = null; panel.updateHigherXp(null); panel.clearRun();
            panel.updateHome("Location unavailable", "Waiting for your location to refresh advice.", "", "", false);
            return;
        }
        Widget bankUi = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
        boolean bankOpen = bankUi != null && !bankUi.isHidden();
        boolean vaultOpen = isVaultOpen();
        // Once storage is closed, keep considering its last scan so advice does not
        // jump away from a nearby patch while the player is still gathering supplies.
        // An open interface uses only that freshly scanned storage, not a stale
        // snapshot from the other interface.
        Map<Integer, Integer> nearbySupplies = bankOpen || vaultOpen
            ? Holdings.combined(bankOpen && bankSeen && nearbyBankFresh ? bank : java.util.Collections.emptyMap(), inventory,
                vaultOpen && vaultSeen && nearbyVaultFresh ? vault : java.util.Collections.emptyMap())
            : available;
        AdvicePlan near = preferNearby() ? AdvicePlan.nearby(level, nearbySupplies, player, nearbyTiles(),
            trees, other, patchStates, farmStates, allFarmPatches) : null;
        AdvicePlan next = near != null ? near : highest;
        nearbyAdvice = near != null;
        higherXpPlan = near != null && highest != null && highest.crop.xpScore > near.crop.xpScore ? highest : null;
        panel.updateHigherXp(higherXpPlan == null ? null : higherXpPlan.crop);
        if (next == null)
        {
            cancelAdvice();
            panel.clearRun();
            panel.updateHome((bankSeen || vaultSeen) ? "No planting suggestion" : "Open your bank or seed vault",
                (bankSeen || vaultSeen) ? "No eligible items and enabled patches found." : "Scan storage to see planting advice.",
                "", "", false);
            return;
        }
        String key = nearbyAdvice + ":" + next.crop.itemId + ":" + bank.getOrDefault(next.crop.itemId, 0) + ":"
            + inventory.getOrDefault(next.crop.itemId, 0) + ":" + vault.getOrDefault(next.crop.itemId, 0) + ":" + vaultSeen + ":" + inventorySeen + ":" + bankSeen + ":" + next.destinations.keySet() + ":" + player.getPlane()
            + ":" + (player.getX() / 16) + ":" + (player.getY() / 16);
        advicePlan = next;
        if (key.equals(adviceKey)) { updateRunOptions(trees, other); return; }
        cancelAdvice();
        advicePlan = next;
        adviceKey = key;
        adviceQuery = "farmers-advice-preview-" + UUID.randomUUID();
        String query = adviceQuery;
        showAdvice("Finding the closest enabled patch…", "", false);
        adviceTimeout = executor.schedule(() -> clientThread.invokeLater(() -> {
            if (running && query.equals(adviceQuery))
            {
                adviceQuery = null;
                adviceTimeout = null;
                showAdvice("Route not found yet.", "Enable Shortest Path or try again.", true);
            }
        }), 20, TimeUnit.SECONDS);
        eventBus.post(ShortestPathProtocol.query(query, next.destinations.keySet()));
    }

    private Set<TreePatch> enabledTrees()
    {
        Set<TreePatch> trees = EnumSet.noneOf(TreePatch.class);
        for (TreePatch patch : TreePatch.values()) {
            String value = configManager.getConfiguration(CONFIG_GROUP, "patch_" + patch.name());
            if (value == null ? patch.defaultEnabled : Boolean.parseBoolean(value)) trees.add(patch);
        }
        return trees;
    }

    private Set<String> enabledOtherPatches()
    {
        Set<String> other = new HashSet<>();
        for (FarmPatch patch : allFarmPatches)
            if (Boolean.parseBoolean(configManager.getConfiguration(CONFIG_GROUP, "other_" + patch.id))) other.add(patch.id);
        return other;
    }

    private void updateAlsoAdvice(Set<TreePatch> trees, Set<String> other)
    {
        long now = clock.instant().getEpochSecond();
        String growing = null;
        WorldPoint growingPoint = null;
        for (TreePatch patch : TreePatch.values())
        {
            if (!trees.contains(patch)) continue;
            TreePatchStatus state = patchStates.get(patch);
            if (state == null) continue;
            String text = patch.label + ": " + AdviceUi.patchText(state.display(now));
            if (state.state == TreePatchStatus.State.READY || state.state == TreePatchStatus.State.MAY_BE_READY)
            { panel.updateAlso(text, patch.point); return; }
            if (growing == null && state.state == TreePatchStatus.State.GROWING) { growing = text; growingPoint = patch.point; }
        }
        for (FarmPatch patch : allFarmPatches)
        {
            if (!other.contains(patch.id)) continue;
            FarmObservation state = farmStates.get(patch.id);
            if (state == null) continue;
            String text = patch.label + ": " + AdviceUi.patchText(state.display(now));
            if (state.state == FarmObservation.State.READY || state.state == FarmObservation.State.MATURE
                || state.state == FarmObservation.State.MAY_BE_READY)
            { panel.updateAlso(text, patch.point); return; }
            if (growing == null && state.state == FarmObservation.State.GROWING && patch.point != null) { growing = text; growingPoint = patch.point; }
        }
        panel.updateAlso(growing == null ? "No growing or ready patches observed." : growing, growingPoint);
    }

    private void updateTrackedPatches(Set<TreePatch> trees, Set<String> other)
    {
        long now = clock.instant().getEpochSecond();
        List<TrackedPatch> items = new java.util.ArrayList<>();
        WorldPoint player = client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation();
        int nearbyDistance = nearbyTiles();
        for (TreePatch patch : TreePatch.values()) {
            TreePatchStatus state = patchStates.get(patch);
            if (state == null || state.crop.isEmpty()) continue;
            boolean ready = trees.contains(patch) && (state.state == TreePatchStatus.State.READY
                || state.state == TreePatchStatus.State.MAY_BE_READY);
            boolean clearNearby = TrackedPatch.nearbyDead(trees.contains(patch), state.state == TreePatchStatus.State.DEAD, player, patch.point, nearbyDistance);
            items.add(new TrackedPatch(patch.label + " · Tree", AdviceUi.patchText(state.display(now)), patch.point, ready, clearNearby));
        }
        for (FarmPatch patch : allFarmPatches) {
            FarmObservation state = farmStates.get(patch.id);
            if (state == null || state.crop.isEmpty()) continue;
            boolean ready = other.contains(patch.id) && (state.state == FarmObservation.State.READY
                || state.state == FarmObservation.State.MATURE || state.state == FarmObservation.State.MAY_BE_READY);
            boolean clearNearby = TrackedPatch.nearbyDead(other.contains(patch.id), state.state == FarmObservation.State.DEAD, player, patch.point, nearbyDistance);
            items.add(new TrackedPatch(patch.label + " · " + patch.type.toString(), AdviceUi.patchText(state.display(now)), patch.point, ready, clearNearby));
        }
        items.sort(java.util.Comparator.comparing((TrackedPatch p) -> !p.clearNearby)
            .thenComparing(p -> !p.ready)
            .thenComparingInt(p -> player == null || p.point == null ? Integer.MAX_VALUE : player.distanceTo(p.point))
            .thenComparing(p -> p.title));
        panel.updateTrackedPatches(items);
    }

    private boolean preferNearby()
    {
        return !"false".equalsIgnoreCase(configManager.getConfiguration(CONFIG_GROUP, "preferNearby"));
    }

    private int nearbyTiles()
    {
        String value = configManager.getConfiguration(CONFIG_GROUP, "nearbyTiles");
        try { return Math.max(1, Math.min(250, Integer.parseInt(value))); }
        catch (NumberFormatException e) { return 50; }
    }

    private int maxWalkTiles()
    {
        String value = configManager.getConfiguration(CONFIG_GROUP, "maxWalkTiles");
        try { return Math.max(0, Math.min(1000, Integer.parseInt(value))); }
        catch (NumberFormatException e) { return 150; }
    }

    private void updateRunOptions(Set<TreePatch> trees, Set<String> other)
    {
        if (adviceTarget == null || advicePlan == null) { panel.clearRun(); return; }
        List<RunOption> options = RunOption.find(adviceTarget, advicePlan.crop,
            client.getRealSkillLevel(Skill.FARMING), Holdings.combined(bank, inventory, vault), trees, other,
            patchStates, farmStates, allFarmPatches, nearbyTiles());
        panel.updateRun(adviceTarget, advicePlan.crop, options, bank, inventory, bankSeen, vault, vaultSeen);
    }

    private void handleAdviceResult(PluginMessage message)
    {
        WorldPoint target = ShortestPathProtocol.selectedTarget(message, adviceQuery, advicePlan.destinations.keySet());
        adviceQuery = null;
        if (adviceTimeout != null) adviceTimeout.cancel(false);
        adviceTimeout = null;
        if (target == null)
        {
            adviceReachable = null;
            showAdvice("No reachable patch found.", "Check Shortest Path and your patch settings.", true);
            return;
        }
        adviceTarget = target;
        adviceLocation = advicePlan.destinations.get(target);
        adviceReachable = (WorldPoint) message.getData().get("target");
        int walk = ShortestPathProtocol.walkingTiles(message);
        String distanceText = walk < 0 ? "Walking distance unavailable; check the route." : "About " + walk + " walking tiles. Check the patch.";
        showAdvice(adviceLocation + " · " + advicePlan.crop.type + " patch",
            nearbyAdvice ? "Nearby by map. " + distanceText : distanceText, true);
        refreshAdvice();
    }

    private void showAdvice(String destination, String message, boolean buttonEnabled)
    {
        if (panel == null || advicePlan == null) return;
        FarmCrop crop = advicePlan.crop;
        PlantingSupplies supplies = PlantingSupplies.forCrop(crop, inventory.getOrDefault(crop.itemId, 0), inventorySeen,
            bank.getOrDefault(crop.itemId, 0), bankSeen, vault.getOrDefault(crop.itemId, 0), vaultSeen, true);
        String detail = supplies.quantities + (supplies.instruction.isEmpty() ? "" : "<br><b>" + supplies.instruction + "</b>")
            + "<br>" + AdviceUi.xp(crop.xpScore) + " estimated";
        panel.updateHome(supplies.action, detail, destination, message, buttonEnabled, supplies.needsAttention);
    }

    private void showAdviceRoute()
    {
        if (!running || advicePlan == null) return;
        if (adviceReachable == null)
        {
            adviceKey = null;
            refreshAdvice();
            return;
        }
        cancelPendingRoute();
        cancelAlsoClear(); activeAlso = null; activeAlsoTarget = null;
        if (panel != null) panel.resetAlsoRoute(" ");
        eventBus.post(ShortestPathProtocol.path(adviceReachable));
        showAdvice(adviceLocation + " · " + advicePlan.crop.type + " patch", "Route requested. Check the patch on arrival.", true);
    }

    private void cancelAdvice()
    {
        adviceQuery = null;
        adviceKey = null;
        advicePlan = null;
        adviceLocation = null;
        adviceReachable = null;
        adviceTarget = null;
        if (adviceTimeout != null) adviceTimeout.cancel(false);
        adviceTimeout = null;
    }
}
