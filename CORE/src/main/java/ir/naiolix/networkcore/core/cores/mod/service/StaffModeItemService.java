package ir.naiolix.networkcore.core.cores.mod.service;

import ir.naiolix.networkcore.configuration.settings.mod.ModItemSettings;
import ir.naiolix.networkcore.core.cores.mod.model.StaffModeAction;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public final class StaffModeItemService {

    private final Supplier<ModItemSettings> settings;
    private final EnumMap<StaffModeAction, ItemStack> cache;

    public StaffModeItemService(Plugin plugin, Supplier<ModItemSettings> settings) {
        this.settings = settings;
        this.cache = new EnumMap<>(StaffModeAction.class);
    }

    public void warmup() {
        this.cache.clear();
        ModItemSettings current = this.settings.get();
        this.cache.put(StaffModeAction.FREEZE, item(
            current.freezeMaterial(),
            current.freezeName(),
            current.freezeLore()
        ));
        this.cache.put(StaffModeAction.INSPECT, item(
            current.inspectMaterial(),
            current.inspectName(),
            current.inspectLore()
        ));
        this.cache.put(StaffModeAction.EXIT, item(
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

        for (Map.Entry<StaffModeAction, ItemStack> entry : this.cache.entrySet()) {
            ItemStack expected = entry.getValue();
            if (expected != null && item.isSimilar(expected)) {
                return Optional.of(entry.getKey());
            }
        }

        return Optional.empty();
    }

    private ItemStack item(String materialName, String name, List<String> lore) {
        ItemBuilder builder = ItemBuilder.of(materialName).name(name);

        for (String line : lore) {
            builder.lore(line);
        }

        return builder.build();
    }

    private int slot(int slot) {
        return Math.max(0, Math.min(8, slot));
    }
}
