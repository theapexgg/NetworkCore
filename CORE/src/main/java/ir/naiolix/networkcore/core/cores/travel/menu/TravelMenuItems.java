package ir.naiolix.networkcore.core.cores.travel.menu;

import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.cores.travel.model.TravelDestination;
import ir.naiolix.networkcore.core.cores.travel.model.TravelMenuType;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.function.Supplier;

public final class TravelMenuItems {

    private static final String ACCENT = "gold";
    private static final String DARK = "dark_gray";

    private final Supplier<TravelSettings> settings;
    private ItemStack cachedBorder;
    private String cachedBorderMaterial;

    public TravelMenuItems(Supplier<TravelSettings> settings) {
        this.settings = settings;
    }

    public void renderFrame(Inventory inventory) {
        ItemStack border = borderItem();
        int size = inventory.getSize();
        int bottomRow = size - 9;

        for (int slot = 0; slot < size; slot++) {
            if (slot < 9 || slot >= bottomRow || slot % 9 == 0 || slot % 9 == 8) {
                inventory.setItem(slot, border);
            }
        }
    }

    public ItemStack header(TravelMenuType type, int page) {
        String name = type == TravelMenuType.HOMES ? "Homes" : "Warps";
        return ItemBuilder.of(type == TravelMenuType.HOMES ? Material.RED_BED : Material.COMPASS)
            .name("<gold><bold>" + name + "</bold></gold>")
            .lore("<gray>Page <white>" + (page + 1) + "</white></gray>")
            .lore("<gray>Click an entry to teleport.</gray>")
            .build();
    }

    public ItemStack destination(TravelDestination destination, TravelMenuType type) {
        Material material = material(type == TravelMenuType.HOMES
            ? settings().gui().homeMaterial()
            : settings().gui().warpMaterial());
        return ItemBuilder.of(material)
            .name("<" + ACCENT + "><bold>" + safe(destination.displayName())
                + "</bold></" + ACCENT + ">")
            .lore("<gray>Server <dark_gray>•</dark_gray> <white>"
                + safe(destination.location().server()) + "</white></gray>")
            .lore("<gray>World <dark_gray>•</dark_gray> <white>"
                + safe(destination.location().world()) + "</white></gray>")
            .lore("<yellow>Click to teleport.</yellow>")
            .build();
    }

    public ItemStack empty(TravelMenuType type) {
        String text = type == TravelMenuType.HOMES ? "No Homes" : "No Warps";
        return ItemBuilder.of(material(settings().gui().emptyMaterial()))
            .name("<red><bold>" + text + "</bold></red>")
            .lore("<gray>There are no entries to show.</gray>")
            .build();
    }

    public ItemStack previous(int page) {
        return ItemBuilder.of(material(settings().gui().previousMaterial()))
            .name("<yellow><bold>Previous Page</bold></yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    public ItemStack next(int page) {
        return ItemBuilder.of(material(settings().gui().nextMaterial()))
            .name("<yellow><bold>Next Page</bold></yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    private ItemStack borderItem() {
        String materialName = settings().gui().borderMaterial();

        if (this.cachedBorder != null && materialName.equals(this.cachedBorderMaterial)) {
            return this.cachedBorder.clone();
        }

        ItemStack border = ItemBuilder.of(material(materialName))
            .name("<" + DARK + "> </" + DARK + ">")
            .build();
        this.cachedBorderMaterial = materialName;
        this.cachedBorder = border.clone();
        return border;
    }

    private Material material(String name) {
        Material material = Material.matchMaterial(name == null ? "STONE" : name);
        return material == null ? Material.STONE : material;
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }

    private TravelSettings settings() {
        return this.settings.get();
    }
}
