package ir.naiolix.networkcore.libraries.gui;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.NetworkCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GuiSessionManager implements Listener {

    private final NetworkCorePlugin plugin;
    private final GuiTemplateRegistry templates;
    private final Map<UUID, GuiSession> sessions;

    public GuiSessionManager(NetworkCorePlugin plugin, GuiTemplateRegistry templates) {
        this.plugin = plugin;
        this.templates = templates;
        this.sessions = new ConcurrentHashMap<>();
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    public GuiSession open(Player player, GuiTemplateKey key) {
        requireMainThread();
        GuiTemplate template = this.templates.find(key)
            .orElseThrow(() -> new IllegalArgumentException("Unknown GUI template: " + key));
        Inventory inventory = Bukkit.createInventory(player, template.size(), LegacyText.inventoryTitle(template.title()));
        template.renderStatic(inventory);

        GuiSession session = new GuiSession(player, inventory, key);
        this.sessions.put(player.getUniqueId(), session);
        player.openInventory(inventory);
        return session;
    }

    public void update(UUID playerId, Map<Integer, ItemStack> changedSlots) {
        requireMainThread();
        GuiSession session = this.sessions.get(playerId);

        if (session == null) {
            return;
        }

        Inventory inventory = session.inventory();
        changedSlots.forEach((slot, item) -> {
            if (slot >= 0 && slot < inventory.getSize()) {
                inventory.setItem(slot, item == null ? null : item.clone());
            }
        });
    }

    public Optional<GuiSession> find(UUID playerId) {
        return Optional.ofNullable(this.sessions.get(playerId));
    }

    public void closeAll() {
        requireMainThread();

        for (GuiSession session : this.sessions.values()) {
            Player viewer = session.viewer();

            if (viewer.isOnline()) {
                viewer.closeInventory();
            }
        }

        this.sessions.clear();
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        GuiSession session = this.sessions.get(playerId);

        if (session != null && session.inventory().equals(event.getInventory())) {
            this.sessions.remove(playerId, session);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.sessions.remove(event.getPlayer().getUniqueId());
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("GUI operations must run on the server thread.");
        }
    }
}
