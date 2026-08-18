package ir.naiolix.networkcore.core.cores.utility.menus;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import ir.naiolix.networkcore.util.compat.InventoryCompat;
import ir.naiolix.networkcore.util.compat.MaterialCompat;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InvSeeMenuService implements Listener {

    private final NetworkCorePlugin plugin;
    private final MiniMessage miniMessage;
    private final Map<UUID, UUID> sessions;
    private final ItemStack border;

    public InvSeeMenuService(NetworkCorePlugin plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
        this.sessions = new ConcurrentHashMap<>();
        this.border = ItemBuilder.of("GRAY_STAINED_GLASS_PANE")
            .name("<black> </black>")
            .build();
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    public void open(Player viewer, Player target) {
        InvSeeMenuHolder holder = new InvSeeMenuHolder(
            viewer.getUniqueId(),
            target.getUniqueId()
        );
        Inventory inventory = Bukkit.createInventory(
            holder,
            InvSeeMenuLayout.SIZE,
            LegacyText.inventoryTitle("<dark_gray>Inspect: <yellow>" + target.getName())
        );
        holder.inventory(inventory);
        this.sessions.put(viewer.getUniqueId(), target.getUniqueId());
        render(inventory, target);
        viewer.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof InvSeeMenuHolder holder)) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            event.setCancelled(true);
            return;
        }

        if (!holder.viewerId().equals(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        if (event.isShiftClick()) {
            event.setCancelled(true);
            return;
        }

        int slot = event.getRawSlot();

        if (slot >= event.getView().getTopInventory().getSize()) {
            return;
        }

        if (!InvSeeMenuLayout.editable(slot)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof InvSeeMenuHolder holder)) {
            return;
        }

        this.sessions.remove(holder.viewerId());
        Optional<Player> target = Optional.ofNullable(Bukkit.getPlayer(holder.targetId()));
        target.ifPresent(player -> sync(event.getInventory(), player));
    }

    private void render(Inventory inventory, Player target) {
        fillGlass(inventory);
        inventory.setItem(InvSeeMenuLayout.HEADER_SLOT, ItemBuilder.of("SPYGLASS")
            .name("<yellow>Inspecting " + target.getName() + "</yellow>")
            .lore("<gray>Armor is separated above inventory.</gray>")
            .build());
        renderEquipment(inventory, target.getInventory());
        renderStorage(inventory, target.getInventory());
    }

    private void fillGlass(Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, this.border);
        }
    }

    private void renderEquipment(Inventory inventory, PlayerInventory playerInventory) {
        ItemStack[] armor = playerInventory.getArmorContents();
        inventory.setItem(InvSeeMenuLayout.BOOTS_SLOT, itemOrEmpty(armor[0]));
        inventory.setItem(InvSeeMenuLayout.LEGGINGS_SLOT, itemOrEmpty(armor[1]));
        inventory.setItem(InvSeeMenuLayout.CHESTPLATE_SLOT, itemOrEmpty(armor[2]));
        inventory.setItem(InvSeeMenuLayout.HELMET_SLOT, itemOrEmpty(armor[3]));
    }

    private void renderStorage(Inventory inventory, PlayerInventory playerInventory) {
        ItemStack[] storage = InventoryCompat.storageContents(playerInventory);

        for (Map.Entry<Integer, Integer> entry : InvSeeMenuLayout.STORAGE_SLOTS.entrySet()) {
            inventory.setItem(entry.getKey(), itemOrEmpty(storage[entry.getValue()]));
        }
    }

    private void sync(Inventory inventory, Player target) {
        PlayerInventory playerInventory = target.getInventory();
        ItemStack[] storage = InventoryCompat.storageContents(playerInventory);

        for (Map.Entry<Integer, Integer> entry : InvSeeMenuLayout.STORAGE_SLOTS.entrySet()) {
            storage[entry.getValue()] = clean(inventory.getItem(entry.getKey()));
        }

        ItemStack[] armor = playerInventory.getArmorContents();
        armor[0] = clean(inventory.getItem(InvSeeMenuLayout.BOOTS_SLOT));
        armor[1] = clean(inventory.getItem(InvSeeMenuLayout.LEGGINGS_SLOT));
        armor[2] = clean(inventory.getItem(InvSeeMenuLayout.CHESTPLATE_SLOT));
        armor[3] = clean(inventory.getItem(InvSeeMenuLayout.HELMET_SLOT));
        InventoryCompat.storageContents(playerInventory, storage);
        playerInventory.setArmorContents(armor);
    }

    private ItemStack itemOrEmpty(ItemStack item) {
        if (item == null || MaterialCompat.isAir(item.getType())) {
            return air();
        }

        return item.clone();
    }

    private ItemStack clean(ItemStack item) {
        if (item == null || MaterialCompat.isAir(item.getType())) {
            return air();
        }

        if (item.isSimilar(this.border)) {
            return air();
        }

        return item.clone();
    }

    private ItemStack air() {
        return new ItemStack(Material.AIR);
    }
}
