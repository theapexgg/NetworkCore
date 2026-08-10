package ir.naiolix.networkcore.libraries.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GuiTemplate {

    private final GuiTemplateKey key;
    private final int size;
    private final Component title;
    private final Map<Integer, ItemStack> staticItems;

    public GuiTemplate(
        GuiTemplateKey key,
        int size,
        Component title,
        Map<Integer, ItemStack> staticItems
    ) {
        if (size < 9 || size > 54 || size % 9 != 0) {
            throw new IllegalArgumentException(
                "GUI size must be between 9 and 54 and divisible by 9"
            );
        }

        this.key = key;
        this.size = size;
        this.title = title;
        this.staticItems = cloneItems(staticItems);
    }

    public GuiTemplateKey key() {
        return this.key;
    }

    public int size() {
        return this.size;
    }

    public Component title() {
        return this.title;
    }

    public void renderStatic(Inventory inventory) {
        this.staticItems.forEach((slot, item) -> inventory.setItem(slot, item.clone()));
    }

    private Map<Integer, ItemStack> cloneItems(Map<Integer, ItemStack> source) {
        Map<Integer, ItemStack> copied = new LinkedHashMap<>();

        source.forEach((slot, item) -> {
            if (slot < 0 || slot >= this.size) {
                throw new IllegalArgumentException("GUI item slot is outside the inventory");
            }

            copied.put(slot, item.clone());
        });

        return Map.copyOf(copied);
    }
}
