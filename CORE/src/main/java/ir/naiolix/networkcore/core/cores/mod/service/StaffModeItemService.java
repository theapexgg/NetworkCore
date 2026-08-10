package ir.naiolix.networkcore.core.cores.mod.service;

import ir.naiolix.networkcore.configuration.settings.mod.ModItemSettings;
import ir.naiolix.networkcore.core.cores.mod.model.StaffModeAction;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public final class StaffModeItemService {

    private final NamespacedKey actionKey;
    private final Supplier<ModItemSettings> settings;
    private final EnumMap<StaffModeAction, ItemStack> cache;

    public StaffModeItemService(Plugin plugin, Supplier<ModItemSettings> settings) {
        this.actionKey = new NamespacedKey(plugin, "staff_mode_action");
        this.settings = settings;
        this.cache = new EnumMap<>(StaffModeAction.class);
    }

    public void warmup() {
        this.cache.clear();
        ModItemSettings current = this.settings.get();
        this.cache.put(StaffModeAction.FREEZE, item(
            StaffModeAction.FREEZE,
            current.freezeMaterial(),
            current.freezeName(),
            current.freezeLore()
        ));
        this.cache.put(StaffModeAction.INSPECT, item(
            StaffModeAction.INSPECT,
            current.inspectMaterial(),
            current.inspectName(),
            current.inspectLore()
        ));
        this.cache.put(StaffModeAction.EXIT, item(
            StaffModeAction.EXIT,
            current.exitMaterial(),
            current.exitName(),
            current.exitLore()
        ));
    }

    public Map<Integer, ItemStack> hotbarItems() {
        ModItemSettings current = this.settings.get();
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        items.put(slot(current.freezeSlot()), this.cache.get(StaffModeAction.FREEZE).clone());
        items.put(slot(current.inspectSlot()), this.cache.get(StaffModeAction.INSPECT).clone());
        items.put(slot(current.exitSlot()), this.cache.get(StaffModeAction.EXIT).clone());
        return items;
    }

    public Optional<StaffModeAction> action(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }

        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        String value = container.get(this.actionKey, PersistentDataType.STRING);

        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(StaffModeAction.valueOf(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private ItemStack item(
        StaffModeAction action,
        String materialName,
        String name,
        List<String> lore
    ) {
        ItemBuilder builder = ItemBuilder.of(material(materialName)).name(name);

        for (String line : lore) {
            builder.lore(line);
        }

        ItemStack item = builder.build();
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        container.set(this.actionKey, PersistentDataType.STRING, action.name());
        item.setItemMeta(meta);
        return item;
    }

    private Material material(String value) {
        if (value == null || value.isBlank()) {
            return Material.STONE;
        }

        try {
            return Material.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException exception) {
            return Material.STONE;
        }
    }

    private int slot(int slot) {
        return Math.max(0, Math.min(8, slot));
    }
}
