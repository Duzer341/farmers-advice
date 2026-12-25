package com.farmersadvice;

import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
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
    private final Map<Integer, Integer> bank = new HashMap<>();
    private boolean bankSeen;
    private FarmersAdvicePanel panel;
    private NavigationButton navButton;
    private volatile boolean running;

    @Override protected void startUp()
    {
        running = true;
        panel = new FarmersAdvicePanel();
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
            }
            return true;
        });
    }

    @Override protected void shutDown()
    {
        running = false;
        toolbar.removeNavigation(navButton);
        bank.clear();
        bankSeen = false;
        panel = null;
        navButton = null;
    }

    @Subscribe public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() == GameState.LOGIN_SCREEN)
        {
            bank.clear();
            bankSeen = false;
            refreshPanel();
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
