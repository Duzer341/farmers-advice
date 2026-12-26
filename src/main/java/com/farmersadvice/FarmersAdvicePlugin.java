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
    private static final String CONFIG_GROUP = "farmersadvice";
    private String pendingRoute;
    private Set<WorldPoint> pendingTargets;
    private ScheduledFuture<?> routeTimeout;
    private final Map<Integer, Integer> bank = new HashMap<>();
    private boolean bankSeen;
    private FarmersAdvicePanel panel;
    private NavigationButton navButton;
    private volatile boolean running;
    private final Map<TreePatch, TreePatchStatus> patchStates = new EnumMap<>(TreePatch.class);
    private final Set<TreePatch> alertedPatches = EnumSet.noneOf(TreePatch.class);
    private String patchProfile;
    private int patchRefreshTicks;

    @Override protected void startUp()
    {
        running = true;
        Set<TreePatch> enabled = EnumSet.noneOf(TreePatch.class);
        for (TreePatch patch : TreePatch.values())
        {
            String value = configManager.getConfiguration(CONFIG_GROUP, "patch_" + patch.name());
            if (value == null ? patch.defaultEnabled : Boolean.parseBoolean(value)) enabled.add(patch);
        }
        panel = new FarmersAdvicePanel(enabled, this::requestRoute, (patch, selected) -> {
            configManager.setConfiguration(CONFIG_GROUP, "patch_" + patch.name(), selected);
            clientThread.invokeLater(() -> {
                cancelPendingRoute();
                if (running && panel != null) panel.routeStatus("Patch choices changed. Request a new route; the previous line remains.");
            });
        });
        navButton = NavigationButton.builder()
            .tooltip("Farmer's Advice")
            .icon(ImageUtil.loadImageResource(getClass(), "/skill_icons/farming.png"))
            .priority(8).panel(panel).build();
        toolbar.addNavigation(navButton);
        clientThread.invokeLater(() -> {
            if (running && client.getGameState() == GameState.LOGGED_IN)
            {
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
        toolbar.removeNavigation(navButton);
        bank.clear();
        bankSeen = false;
        panel = null;
        navButton = null;
        patchStates.clear();
        alertedPatches.clear();
        patchProfile = null;
    }

    @Subscribe public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() == GameState.LOGIN_SCREEN)
        {
            bank.clear();
            bankSeen = false;
            cancelPendingRoute();
            if (panel != null) panel.routeStatus("Log in and request a route.");
            refreshPanel();
            patchProfile = null;
            patchStates.clear();
            alertedPatches.clear();
            if (panel != null)
            {
                Map<TreePatch, TreePatchStatus> unknown = new EnumMap<>(TreePatch.class);
                for (TreePatch patch : TreePatch.values()) unknown.put(patch, TreePatchStatus.unknown());
                panel.updatePatchStates(unknown, java.time.Instant.now().getEpochSecond());
            }
        }
    }

    @Subscribe public void onItemContainerChanged(ItemContainerChanged event)
    {
        if (event.getContainerId() == InventoryID.BANK && event.getItemContainer() != null)
            scanBank(event.getItemContainer());
    }

    @Subscribe public void onStatChanged(StatChanged event)
    {
        if (event.getSkill() == Skill.FARMING) refreshPanel();
    }

    @Subscribe public void onGameTick(GameTick event)
    {
        if (client.getGameState() == GameState.LOGGED_IN && ++patchRefreshTicks >= 25)
        {
            patchRefreshTicks = 0;
            refreshPatchStates();
        }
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
            patchProfile = profile;
        }
        long now = java.time.Instant.now().getEpochSecond();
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
    }


    private void requestRoute(Set<TreePatch> selected)
    {
        // Copy on the Swing thread; all request and result state belongs to the client thread.
        Set<TreePatch> snapshot = EnumSet.noneOf(TreePatch.class);
        snapshot.addAll(selected);
        clientThread.invokeLater(() -> {
            if (!running || panel == null) return;
            cancelPendingRoute();
            if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
            {
                panel.routeStatus("Log in before requesting a route.");
                return;
            }
            Set<WorldPoint> targets = TreePatch.candidates(snapshot, client.getRealSkillLevel(Skill.FARMING));
            if (targets.isEmpty())
            {
                panel.routeStatus("No enabled tree patches available at your Farming level.");
                return;
            }
            pendingTargets = targets;
            String id = "farmers-advice-" + UUID.randomUUID();
            pendingRoute = id;
            panel.routeStatus("Asking Shortest Path for the closest enabled patch…");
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
        if (!"shortestpath".equals(message.getNamespace()) || !"result".equals(message.getName())
            || message.getData() == null) return;
        Map<String, Object> result = message.getData();
        clientThread.invokeLater(() -> {
            if (!running || pendingRoute == null || !pendingRoute.equals(result.get("id"))) return;
            WorldPoint target = ShortestPathProtocol.selectedTarget(message, pendingRoute, pendingTargets);
            if (target == null)
            {
                String failure = ShortestPathProtocol.failureDescription(message, pendingTargets);
                cancelPendingRoute();
                if (panel != null) panel.routeStatus(failure);
                return;
            }
            TreePatch patch = TreePatch.at(target);
            WorldPoint reachable = (WorldPoint) result.get("target");
            cancelPendingRoute();
            eventBus.post(ShortestPathProtocol.path(reachable));
            if (panel != null) panel.routeStatus("Route requested: " + patch.label + ". Patch status is unknown.");
        });
    }

    private void cancelPendingRoute()
    {
        pendingRoute = null;
        pendingTargets = null;
        if (routeTimeout != null) routeTimeout.cancel(false);
        routeTimeout = null;
    }

    private void scanBank(ItemContainer container)
    {
        bank.clear();
        bank.putAll(BankScanner.scan(container.getItems(),
            id -> itemManager.getItemComposition(id).getPlaceholderTemplateId() != -1,
            itemManager::canonicalize));
        bankSeen = true;
        refreshPanel();
    }

    private void refreshPanel()
    {
        if (panel == null) return;
        int level = client.getGameState() == GameState.LOGGED_IN ? client.getRealSkillLevel(Skill.FARMING) : 0;
        int oak = bank.getOrDefault(CropRecommendation.TREES.get(0).itemId, 0);
        int willow = bank.getOrDefault(CropRecommendation.TREES.get(1).itemId, 0);
        CropRecommendation best = bankSeen ? CropRecommendation.best(level, bank) : null;
        panel.update(bankSeen, level, oak, willow, best);
    }
}
