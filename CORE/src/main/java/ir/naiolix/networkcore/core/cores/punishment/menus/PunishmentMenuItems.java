package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.function.Supplier;

public final class PunishmentMenuItems {

    private static final String ACCENT = "gold";
    private static final String MUTED = "dark_gray";
    private static final String DARK = "dark_gray";

    private final Supplier<PunishmentSettings> settings;
    private final PunishmentMessageService messages;
    private ItemStack cachedBorder;
    private String cachedBorderMaterial;

    public PunishmentMenuItems(
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages
    ) {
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
            .name("<gold><bold>NetworkCore</bold></gold>")
            .lore("<dark_gray>━━━━━━━━━━━━━━━━━━━━</dark_gray>")
            .lore("<gray>Target <dark_gray>•</dark_gray> <white>" + safe(target) + "</white>")
            .lore("<gray>View <dark_gray>•</dark_gray> <" + ACCENT + ">"
                + safe(context) + "</" + ACCENT + ">")
            .lore("<dark_gray>━━━━━━━━━━━━━━━━━━━━</dark_gray>")
            .build();
    }

    public ItemStack selectTypeItem(PunishmentType type) {
        return ItemBuilder.of(selectIcon(type))
            .name("<" + ACCENT + ">" + title(type) + "</" + ACCENT + ">")
            .lore("<gray>Open configured " + lowerTitle(type) + " reasons.</gray>")
            .lore("<dark_gray>Reasons show as paper items.</dark_gray>")
            .lore("<yellow>Click to continue.</yellow>")
            .build();
    }

    public ItemStack previousItem(int page) {
        return ItemBuilder.of(material(settings().gui().previousMaterial()))
            .name("<yellow>Previous</yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    public ItemStack nextItem(int page, int maxPage) {
        return ItemBuilder.of(material(settings().gui().nextMaterial()))
            .name("<yellow>Next</yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .lore("<gray>Last page: <white>" + (maxPage + 1) + "</white></gray>")
            .build();
    }

    public ItemStack backItem() {
        return ItemBuilder.of(material(settings().gui().backMaterial()))
            .name("<yellow>Back</yellow>")
            .lore("<gray>Return to the previous menu.</gray>")
            .build();
    }

    public ItemStack reasonItem(PunishmentReason reason) {
        return ItemBuilder.of(Material.PAPER)
            .name("<yellow>" + safe(reason.name()) + "</yellow>")
            .lore("<gray>Type: <white>" + title(reason.type()) + "</white></gray>")
            .lore("<gray>Duration: <white>" + safe(reason.duration()) + "</white></gray>")
            .lore("<gray>Reason: <white>" + safe(reason.reason()) + "</white></gray>")
            .lore("<yellow>Click to apply this punishment.</yellow>")
            .build();
    }

    public ItemStack historyItem(PunishmentRecord record) {
        return ItemBuilder.of(historyIcon(record))
            .name(historyName(record))
            .lore("<dark_gray>Record #" + shortId(record) + "</dark_gray>")
            .lore("<gray>Status: " + statusText(record) + "</gray>")
            .lore("<gray>Target: <white>" + safe(record.targetName()) + "</white></gray>")
            .lore("<gray>Issuer: <white>" + safe(record.issuerName()) + "</white></gray>")
            .lore("<gray>Date: <white>" + this.messages.formatInstant(record.createdAt())
                + "</white></gray>")
            .lore("<gray>Expires: <white>" + this.messages.formatInstant(record.expiresAt())
                + "</white></gray>")
            .lore("<gray>Reason: <white>" + safe(record.reason()) + "</white></gray>")
            .lore(revokeLine(record))
            .build();
    }


    public ItemStack categoryMenuItem(PunishmentHistoryFilter filter) {
        return ItemBuilder.of(categoryIcon(filter))
            .name("<yellow>" + filter.label() + "</yellow>")
            .lore("<gray>Choose which records should be shown.</gray>")
            .lore("<dark_gray>Next: active or previous records.</dark_gray>")
            .build();
    }

    public ItemStack statusMenuItem(
        PunishmentHistoryStatus status,
        PunishmentHistoryFilter filter
    ) {
        return ItemBuilder.of(statusIcon(status))
            .name("<yellow>" + status.label() + "</yellow>")
            .lore("<gray>Show <white>" + filter.label() + "</white> records.</gray>")
            .lore("<dark_gray>Click to open the record list.</dark_gray>")
            .build();
    }

    public ItemStack categoryTab(PunishmentHistoryFilter filter, boolean selected) {
        Material icon = selected ? Material.YELLOW_STAINED_GLASS_PANE : Material.GRAY_DYE;
        String name = selected
            ? "<yellow>" + filter.label() + "</yellow>"
            : "<gray>" + filter.label() + "</gray>";

        return ItemBuilder.of(icon)
            .name(name)
            .lore(selected
                ? "<gray>Showing this category.</gray>"
                : "<gray>Click to show " + filter.label().toLowerCase(Locale.ROOT) + ".</gray>")
            .build();
    }

    public ItemStack statusTab(PunishmentHistoryStatus status, boolean selected) {
        Material icon = selected ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_DYE;
        String name = selected
            ? "<yellow>" + status.label() + "</yellow>"
            : "<gray>" + status.label() + "</gray>";

        return ItemBuilder.of(icon)
            .name(name)
            .lore(selected
                ? "<gray>Showing this status.</gray>"
                : "<gray>Click to show " + status.label().toLowerCase(Locale.ROOT) + ".</gray>")
            .build();
    }

    public ItemStack emptyHistoryItem(PunishmentMenuSession session) {
        return ItemBuilder.of(material(settings().gui().emptyMaterial()))
            .name("<gray>No Records</gray>")
            .lore("<gray>No matching punishment records were found.</gray>")
            .lore("<dark_gray>Try another category or status tab.</dark_gray>")
            .build();
    }

    public ItemStack emptyReasonsItem(PunishmentType type) {
        return ItemBuilder.of(Material.MAP)
            .name("<gray>No Reasons</gray>")
            .lore("<gray>No configured " + lowerTitle(type) + " reasons were found.</gray>")
            .lore("<dark_gray>Add them in cores/punishment.yml.</dark_gray>")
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


    private Material categoryIcon(PunishmentHistoryFilter filter) {
        return switch (filter) {
            case ALL -> Material.BOOK;
            case BANS -> Material.REDSTONE_BLOCK;
            case MUTES -> Material.NOTE_BLOCK;
            case WARNS -> Material.PAPER;
            case BLACKLISTS -> Material.BARRIER;
        };
    }

    private Material statusIcon(PunishmentHistoryStatus status) {
        return switch (status) {
            case ALL -> Material.CLOCK;
            case ACTIVE -> Material.LIME_DYE;
            case PREVIOUS -> Material.GRAY_DYE;
        };
    }

    private Material selectIcon(PunishmentType type) {
        return switch (type) {
            case BAN -> Material.IRON_AXE;
            case MUTE -> Material.NOTE_BLOCK;
            case WARN -> Material.PAPER;
            case KICK -> Material.IRON_BOOTS;
            case BLACKLIST -> Material.BARRIER;
        };
    }

    private Material historyIcon(PunishmentRecord record) {
        if (!record.active()) {
            return Material.GRAY_DYE;
        }

        return switch (record.type()) {
            case BAN -> Material.REDSTONE_BLOCK;
            case MUTE -> Material.NOTE_BLOCK;
            case WARN -> Material.PAPER;
            case KICK -> Material.IRON_BOOTS;
            case BLACKLIST -> Material.BARRIER;
        };
    }

    private Material material(String name) {
        Material material = Material.matchMaterial(name == null ? "STONE" : name);
        return material == null ? Material.STONE : material;
    }

    private String historyName(PunishmentRecord record) {
        String color = record.active() ? "red" : MUTED;
        return "<" + color + ">" + record.type().name() + "</" + color + ">";
    }

    private String title(PunishmentType type) {
        String name = type.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private String lowerTitle(PunishmentType type) {
        return title(type).toLowerCase(Locale.ROOT);
    }

    private String statusText(PunishmentRecord record) {
        if (record.active()) {
            return "<green>Active</green>";
        }

        return "<gray>Previous</gray>";
    }

    private String revokeLine(PunishmentRecord record) {
        if (record.revokedAt() == null) {
            return "<dark_gray>Not revoked.</dark_gray>";
        }

        return "<gray>Revoked: <white>" + this.messages.formatInstant(record.revokedAt())
            + "</white></gray>";
    }

    private String shortId(PunishmentRecord record) {
        return record.id().toString().substring(0, 8);
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }

    private PunishmentSettings settings() {
        return this.settings.get();
    }
}
