package com.farmersadvice;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.overlay.OverlayManager;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Offline scenario driver. No game, network, real scheduler, or account is involved. */
final class FarmingSandbox implements AutoCloseable
{
    static final long START = 1_700_000_000L;
    final FarmersAdvicePlugin plugin = new FarmersAdvicePlugin();
    final Client client = mock(Client.class);
    final Player player = mock(Player.class);
    final ClientThread thread = mock(ClientThread.class);
    final ItemManager items = mock(ItemManager.class);
    final ConfigManager config = mock(ConfigManager.class);
    final Notifier notifier = mock(Notifier.class);
    final EventBus bus = new EventBus(error -> { throw new AssertionError("Event handler failed", error); });
    final ScheduledExecutorService scheduler = mock(ScheduledExecutorService.class);
    final Queue<Runnable> clientQueue = new ArrayDeque<>();
    final List<PluginMessage> messages = new ArrayList<>();
    final List<FakeTimer> timers = new ArrayList<>();
    final Map<String, String> choices = new HashMap<>(), patches = new HashMap<>();
    final Map<Integer, ItemContainer> containers = new HashMap<>();
    final Map<Integer, ItemComposition> itemDefinitions = new HashMap<>();
    final Widget bank = mock(Widget.class), vault = mock(Widget.class);
    final MutableClock clock = new MutableClock();
    FarmersAdvicePanel panel;

    FarmingSandbox() throws Exception
    {
        when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
        when(client.getLocalPlayer()).thenReturn(player);
        when(client.getRealSkillLevel(Skill.FARMING)).thenReturn(47);
        when(client.getWorldType()).thenReturn(java.util.EnumSet.noneOf(net.runelite.api.WorldType.class));
        when(client.getItemContainer(anyInt())).thenAnswer(a -> containers.get(a.getArgument(0)));
        when(client.getWidget(InterfaceID.Bankmain.UNIVERSE)).thenReturn(bank);
        when(client.getWidget(InterfaceID.SeedVault.UNIVERSE)).thenReturn(vault);
        when(bank.isHidden()).thenReturn(true); when(vault.isHidden()).thenReturn(true);
        when(config.getRSProfileKey()).thenReturn("sandbox-character");
        when(config.getConfiguration(eq("farmersadvice"), anyString())).thenAnswer(a -> choices.get(a.getArgument(1)));
        when(config.getRSProfileConfiguration(eq("timetracking"), anyString())).thenAnswer(a -> patches.get(config.getRSProfileKey() + "/" + a.getArgument(1)));
        doAnswer(a -> { choices.put(a.getArgument(1), String.valueOf((Object) a.getArgument(2))); return null; })
            .when(config).setConfiguration(eq("farmersadvice"), anyString(), any(Object.class));
        doAnswer(a -> { choices.put(a.getArgument(1), a.getArgument(2)); return null; })
            .when(config).setConfiguration(eq("farmersadvice"), anyString(), anyString());
        ItemComposition ordinary = mock(ItemComposition.class);
        when(ordinary.getNote()).thenReturn(-1); when(ordinary.getPlaceholderTemplateId()).thenReturn(-1);
        when(items.getItemComposition(anyInt())).thenAnswer(a -> itemDefinitions.getOrDefault(a.getArgument(0), ordinary));
        when(items.canonicalize(anyInt())).thenAnswer(a -> a.getArgument(0));
        doAnswer(a -> { clientQueue.add(a.getArgument(0)); return null; }).when(thread).invokeLater(any(Runnable.class));
        doAnswer(a -> { BooleanSupplier action = a.getArgument(0); clientQueue.add(action::getAsBoolean); return null; })
            .when(thread).invokeLater(any(BooleanSupplier.class));
        when(scheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class)))
            .thenAnswer(a -> {
                FakeTimer timer = new FakeTimer(a.getArgument(0), a.getArgument(1), a.getArgument(2));
                timers.add(timer); return timer.future;
            });
        inject("client", client); inject("clientThread", thread); inject("eventBus", bus);
        inject("itemManager", items); inject("configManager", config); inject("executor", scheduler);
        inject("notifier", notifier); inject("toolbar", mock(ClientToolbar.class));
        inject("overlayManager", mock(OverlayManager.class)); inject("supplyOverlay", new SupplyHighlightOverlay(items));
        inject("patchReminderOverlay", new PatchReminderOverlay(client, items));
        inject("clock", clock);
        choices.put("setupCompleted", "true");
        bus.register(plugin);
        bus.register(PluginMessage.class, messages::add, 0);
    }

    void start() throws Exception
    {
        plugin.startUp(); panel = (FarmersAdvicePanel) field("panel").get(plugin); drain();
    }
    void position(WorldPoint point) { when(player.getWorldLocation()).thenReturn(point); }
    void state(String trackingKey, int value) { patches.put(config.getRSProfileKey() + "/" + trackingKey, value + ":" + clock.instant().getEpochSecond()); }
    void defineItem(int id, boolean noted, boolean placeholder)
    {
        ItemComposition composition = mock(ItemComposition.class);
        when(composition.getNote()).thenReturn(noted ? 1 : -1);
        when(composition.getPlaceholderTemplateId()).thenReturn(placeholder ? 1 : -1);
        itemDefinitions.put(id, composition);
    }
    void container(int id, Item... entries) throws Exception
    {
        ItemContainer c = mock(ItemContainer.class); when(c.getItems()).thenReturn(entries); containers.put(id, c);
        bus.post(new ItemContainerChanged(id, c)); drain();
    }
    void tick(int count) throws Exception { for (int i = 0; i < count; i++) { bus.post(new GameTick()); drain(); } }
    void respond(PluginMessage request, WorldPoint target) throws Exception
    {
        Map<String, Object> data = new HashMap<>(); data.put("id", request.getData().get("id"));
        data.put("reached", true); data.put("target", target); data.put("path", Collections.singletonList(target));
        bus.post(new PluginMessage("shortestpath", "result", data)); drain();
    }
    void openTravelScan() throws Exception
    {
        click("Settings"); click("Recommended patches"); click("Find recommended patches");
    }
    @SuppressWarnings("unchecked")
    List<TravelOpportunity> travelOptions() throws Exception
    {
        Field f = FarmersAdvicePanel.class.getDeclaredField("currentTravelOptions"); f.setAccessible(true);
        final List<TravelOpportunity> snapshot = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            try { snapshot.addAll((List<TravelOpportunity>) f.get(panel)); }
            catch (IllegalAccessException e) { throw new AssertionError(e); }
        });
        return snapshot;
    }
    /** Supply synthetic walk paths: these do not model obstacles or prove real-world accessibility. */
    List<PluginMessage> completeTravelScan(java.util.function.Function<PluginMessage, String> mode) throws Exception
    {
        List<PluginMessage> requests = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            String id = (String) field("travelRouteQuery").get(plugin);
            if (id == null) return requests;
            PluginMessage request = last("query", id); requests.add(request);
            WorldPoint start = (WorldPoint) request.getData().get("start");
            WorldPoint end = (WorldPoint) ((java.util.Collection<?>) request.getData().get("target")).iterator().next();
            Map<String, Object> result = new HashMap<>();
            result.put("id", id); result.put("start", start); result.put("target", end); result.put("reached", true);
            List<WorldPoint> path = new ArrayList<>(); path.add(start);
            WorldPoint point = start;
            while (!point.equals(end)) {
                point = new WorldPoint(point.getX() + Integer.compare(end.getX(), point.getX()),
                    point.getY() + Integer.compare(end.getY(), point.getY()), point.getPlane());
                path.add(point);
            }
            String responseMode = mode.apply(request);
            if ("detour".equals(responseMode)) {
                WorldPoint adjacent = new WorldPoint(start.getX() + 1, start.getY(), start.getPlane());
                for (int n = 0; n < 101; n++) { path.add(1, adjacent); path.add(2, start); }
            }
            result.put("path", path);
            result.put("transports", "unknown".equals(responseMode)
                ? Collections.singletonList(Collections.singletonMap("origin", start)) : Collections.emptyList());
            bus.post(new PluginMessage("shortestpath", "result", result)); drain();
        }
        throw new AssertionError("Travel scan did not finish within 500 replies");
    }

    PluginMessage last(String name, String idPrefix)
    {
        for (int i = messages.size() - 1; i >= 0; i--) {
            PluginMessage m = messages.get(i); Object id = m.getData().get("id");
            if (name.equals(m.getName()) && (idPrefix == null || id != null && id.toString().startsWith(idPrefix))) return m;
        }
        throw new AssertionError("No message " + name + " " + idPrefix);
    }
    long count(String name) { return messages.stream().filter(m -> name.equals(m.getName())).count(); }
    void click(String text) throws Exception
    {
        SwingUtilities.invokeAndWait(() -> button(panel, text).doClick()); drain();
    }
    void setVisibleSpinner(int value) throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            javax.swing.JSpinner spinner = findSpinner(panel);
            if (spinner == null) throw new AssertionError("No visible spinner");
            spinner.setValue(value);
        });
        drain();
    }
    private static javax.swing.JSpinner findSpinner(Component component)
    {
        if (!component.isVisible()) return null;
        if (component instanceof javax.swing.JSpinner) return (javax.swing.JSpinner) component;
        if (component instanceof Container) for (Component child : ((Container) component).getComponents()) {
            javax.swing.JSpinner found = findSpinner(child); if (found != null) return found;
        }
        return null;
    }
    String label(String name) throws Exception
    {
        Field f = FarmersAdvicePanel.class.getDeclaredField(name); f.setAccessible(true);
        JLabel label = (JLabel) f.get(panel);
        final String[] value = {null}; SwingUtilities.invokeAndWait(() -> value[0] = label.getText());
        return value[0];
    }
    boolean text(String fragment) throws Exception
    {
        final boolean[] found = {false};
        SwingUtilities.invokeAndWait(() -> found[0] = contains(panel, fragment));
        return found[0];
    }
    private static boolean contains(Component c, String text)
    {
        if (c instanceof JLabel && ((JLabel)c).getText().contains(text)) return true;
        if (c instanceof AbstractButton && ((AbstractButton)c).getText().contains(text)) return true;
        if (c instanceof Container) for (Component child : ((Container)c).getComponents()) if (contains(child, text)) return true;
        return false;
    }
    private static AbstractButton button(Component c, String text)
    {
        if (c instanceof AbstractButton && ((AbstractButton)c).getText().contains(text) && c.isVisible()) return (AbstractButton)c;
        if (c instanceof Container) for (Component child : ((Container)c).getComponents()) {
            AbstractButton found = buttonOrNull(child, text); if (found != null) return found;
        }
        throw new AssertionError("Button not found: " + text);
    }
    private static AbstractButton buttonOrNull(Component c, String text)
    {
        if (c instanceof AbstractButton && ((AbstractButton)c).getText().contains(text) && c.isVisible()) return (AbstractButton)c;
        if (c instanceof Container) for (Component child : ((Container)c).getComponents()) {
            AbstractButton found = buttonOrNull(child, text); if (found != null) return found;
        }
        return null;
    }
    void drain() throws Exception
    {
        for (int pass = 0; pass < 100; pass++) {
            Runnable task; while ((task = clientQueue.poll()) != null) task.run();
            SwingUtilities.invokeAndWait(() -> { });
            if (clientQueue.isEmpty()) return;
        }
        throw new AssertionError("Scenario did not settle");
    }
    java.awt.image.BufferedImage renderSidebar(int width) throws Exception
    {
        final java.awt.image.BufferedImage[] result = {null};
        SwingUtilities.invokeAndWait(() -> {
            panel.setSize(width, Math.max(1000, panel.getPreferredSize().height));
            layoutTree(panel);
            panel.dispatchEvent(new java.awt.event.ComponentEvent(panel, java.awt.event.ComponentEvent.COMPONENT_RESIZED));
        });
        SwingUtilities.invokeAndWait(() -> {
            int height = Math.max(1000, panel.getPreferredSize().height);
            panel.setSize(width, height); layoutTree(panel);
            java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = image.createGraphics();
            try { panel.printAll(graphics); } finally { graphics.dispose(); }
            result[0] = image;
        });
        return result[0];
    }
    private static void layoutTree(Container parent)
    {
        parent.doLayout();
        for (Component child : parent.getComponents()) if (child instanceof Container) layoutTree((Container) child);
    }
    @SuppressWarnings("unchecked")
    Map<Integer, Integer> storage(String name) throws Exception
    { return new HashMap<>((Map<Integer, Integer>) field(name).get(plugin)); }
    boolean seen(String name) throws Exception { return field(name).getBoolean(plugin); }
    void fireTimer(long seconds) throws Exception
    {
        for (int i = timers.size() - 1; i >= 0; i--) {
            FakeTimer timer = timers.get(i);
            if (!timer.cancelled && !timer.completed && timer.unit.toSeconds(timer.delay) == seconds) {
                timer.action.run(); timer.completed = true; drain(); return;
            }
        }
        throw new AssertionError("No active timer: " + seconds);
    }
    static final class FakeTimer
    {
        final Runnable action; final long delay; final TimeUnit unit;
        final ScheduledFuture<?> future = mock(ScheduledFuture.class);
        boolean cancelled, completed;
        FakeTimer(Runnable action, long delay, TimeUnit unit) {
            this.action = action; this.delay = delay; this.unit = unit;
            when(future.cancel(anyBoolean())).thenAnswer(a -> { cancelled = true; return true; });
            when(future.isCancelled()).thenAnswer(a -> cancelled);
        }
    }
    private Field field(String name) throws Exception { Field f = FarmersAdvicePlugin.class.getDeclaredField(name); f.setAccessible(true); return f; }
    private void inject(String name, Object value) throws Exception { field(name).set(plugin, value); }
    @Override public void close() throws Exception { plugin.shutDown(); bus.unregister(plugin); drain(); }
    static final class MutableClock extends Clock
    {
        private long seconds = START;
        void advance(long seconds) { this.seconds += seconds; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochSecond(seconds); }
    }
}
