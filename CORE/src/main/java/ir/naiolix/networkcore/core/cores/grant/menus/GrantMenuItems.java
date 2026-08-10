package ir.naiolix.networkcore.core.cores.grant.menus;

import ir.naiolix.networkcore.configuration.settings.grant.GrantSettings;
import ir.naiolix.networkcore.core.cores.grant.message.GrantMessageService;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.util.function.Supplier;

public final class GrantMenuItems {

    private static final String ACCENT = "gold";
    private static final String DARK = "dark_gray";

    private final Supplier<GrantSettings> settings;
    private final GrantMessageService messages;
    private ItemStack cachedBorder;
    private String cachedBorderMaterial;

    public GrantMenuItems(Supplier<GrantSettings> settings, GrantMessageService messages) {
        this.settings = settings;
        this.messages = messages;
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

    public ItemStack headerItem(String target, String context) {
        return ItemBuilder.of(Material.NETHER_STAR)
            .name("<gold><bold>Grant Manager</bold></gold>")
            .lore("<gray>Target <dark_gray>•</dark_gray> <white>" + safe(target) + "</white>")
            .lore("<gray>Menu <dark_gray>•</dark_gray> <" + ACCENT + ">"
                + safe(context) + "</" + ACCENT + ">")
            .build();
    }

    public ItemStack rankItem(GrantRankOption rank) {
        return ItemBuilder.of(Material.NAME_TAG)
            .name("<" + ACCENT + "><bold>" + safe(rank.displayName()) + "</bold></" + ACCENT + ">")
            .lore("<gray>Real LuckPerms group</gray>")
            .lore("<dark_gray>•</dark_gray> <gray>Name: <white>"
                + safe(rank.groupName()) + "</white></gray>")
            .lore("<dark_gray>•</dark_gray> <gray>Durations: <white>"
                + rank.durations().size() + "</white></gray>")
            .lore("<yellow>Click to choose a duration.</yellow>")
            .build();
    }

    public ItemStack durationItem(Duration duration) {
        return ItemBuilder.of(duration.isZero() ? Material.NETHER_STAR : Material.CLOCK)
            .name("<" + ACCENT + "><bold>" + durationName(duration) + "</bold></" + ACCENT + ">")
            .lore("<gray>This creates a real LuckPerms node.</gray>")
            .lore("<dark_gray>•</dark_gray> <gray>Duration: <white>"
                + durationName(duration) + "</white></gray>")
            .lore("<yellow>Click to grant now.</yellow>")
            .build();
    }

    public ItemStack noRanksItem() {
        return ItemBuilder.of(Material.BARRIER)
            .name("<red><bold>No LuckPerms Groups</bold></red>")
            .lore("<gray>No loaded LuckPerms groups were found.</gray>")
            .lore("<gray>Create or load groups in LuckPerms first.</gray>")
            .build();
    }

    public ItemStack previousItem(int page) {
        return ItemBuilder.of(material(settings().gui().previousMaterial()))
            .name("<yellow><bold>Previous Page</bold></yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    public ItemStack nextItem(int page) {
        return ItemBuilder.of(material(settings().gui().nextMaterial()))
            .name("<yellow><bold>Next Page</bold></yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    public ItemStack backItem() {
        return ItemBuilder.of(material(settings().gui().backMaterial()))
            .name("<yellow><bold>Back</bold></yellow>")
            .lore("<gray>Return to real rank selection.</gray>")
            .build();
    }

    public String durationName(Duration duration) {
        if (duration.isZero()) {
            return "Permanent";
        }

        return this.messages.describe(java.time.Instant.now().plus(duration));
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

    private GrantSettings settings() {
        return this.settings.get();
    }
}
