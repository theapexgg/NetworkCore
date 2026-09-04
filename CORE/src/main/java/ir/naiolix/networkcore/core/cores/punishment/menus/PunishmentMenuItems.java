package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import ir.naiolix.networkcore.util.compat.PlayerCompat;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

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
        ItemStack item = ItemBuilder.of("PLAYER_HEAD")
            .name("<gold><bold>" + safe(target) + "</bold></gold>")
            .lore("<gray>" + safe(context) + "</gray>")
            .build();
        if (item.getItemMeta() instanceof SkullMeta meta) {
            Player online = Bukkit.getPlayerExact(target);
            if (online != null) {
                PlayerCompat.skullOwner(meta, online);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    public ItemStack hubBanItem() {
        return ItemBuilder.of("RED_TERRACOTTA")
            .name("<red><bold>Ban</bold></red>")
            .lore("<gray>Send to labour camp.</gray>")
            .lore("<yellow>Click to choose a category.</yellow>")
            .build();
    }

    public ItemStack hubMuteItem() {
        return ItemBuilder.of("YELLOW_TERRACOTTA")
            .name("<yellow><bold>Mute</bold></yellow>")
            .lore("<gray>Mute in chat.</gray>")
            .lore("<yellow>Click to choose a category.</yellow>")
            .build();
    }

    public ItemStack hubBlacklistItem() {
        return ItemBuilder.of("BLACK_TERRACOTTA")
            .name("<dark_red><bold>Blacklist</bold></dark_red>")
            .lore("<gray>Deny login entirely.</gray>")
            .lore("<yellow>Click to confirm.</yellow>")
            .build();
    }

    public ItemStack hubKickItem() {
        return ItemBuilder.of("ORANGE_TERRACOTTA")
            .name("<gold><bold>Kick</bold></gold>")
            .lore("<gray>Kick if online.</gray>")
            .lore("<yellow>Click to confirm.</yellow>")
            .build();
    }

    public ItemStack hubWarnItem() {
        return ItemBuilder.of("LIME_TERRACOTTA")
            .name("<green><bold>Warn</bold></green>")
            .lore("<gray>Issue a warning.</gray>")
            .lore("<yellow>Click to confirm.</yellow>")
            .build();
    }

    public ItemStack hubHistoryItem() {
        return ItemBuilder.of("BOOK")
            .name("<aqua><bold>History</bold></aqua>")
            .lore("<gray>View punishment history.</gray>")
            .lore("<yellow>Click to open.</yellow>")
            .build();
    }

    public ItemStack hubCloseItem() {
        return ItemBuilder.of("BARRIER")
            .name("<red><bold>Close</bold></red>")
            .lore("<gray>Close this menu.</gray>")
            .build();
    }

    public ItemStack revokeItem(PunishmentType type, boolean active) {
        if (!active) {
            return null;
        }

        return switch (type) {
            case BAN -> ItemBuilder.of("LIME_TERRACOTTA")
                .name("<red><bold>Unban</bold></red>")
                .lore("<gray>Remove the active ban.</gray>")
                .lore("<yellow>Click to revoke.</yellow>")
                .build();
            case MUTE -> ItemBuilder.of("YELLOW_TERRACOTTA")
                .name("<yellow><bold>Unmute</bold></yellow>")
                .lore("<gray>Remove the active mute.</gray>")
                .lore("<yellow>Click to revoke.</yellow>")
                .build();
            case BLACKLIST -> ItemBuilder.of("RED_TERRACOTTA")
                .name("<dark_red><bold>Unblacklist</bold></dark_red>")
                .lore("<gray>Remove the active blacklist.</gray>")
                .lore("<yellow>Click to revoke.</yellow>")
                .build();
            default -> null;
        };
    }

    public ItemStack ladderItem(PunishmentLadder ladder, PunishmentLadderChoice choice) {
        boolean ban = ladder.type() == PunishmentType.BAN;
        ItemBuilder builder = ItemBuilder.of(ban ? "RED_TERRACOTTA" : "YELLOW_TERRACOTTA")
            .name((ban ? "<red><bold>" : "<yellow><bold>") + safe(ladder.category())
                + "</bold>" + (ban ? "</red>" : "</yellow>"));
        builder.lore("<dark_gray>----------------</dark_gray>");

        if (!ladder.template()) {
            builder.lore("<gray>Tier: <yellow>" + choice.tier() + "</yellow><gray> / "
                + choice.maxTier() + "</gray>");
        }

        return builder
            .lore("<gray>If issued now: <gold>" + safe(choice.duration()) + "</gold></gray>")
            .lore("")
            .lore("<yellow>Click to punish.</yellow>")
            .build();
    }

    public ItemStack confirmInfoItem(PunishmentConfirmAction action, String target) {
        return ItemBuilder.of("PAPER")
            .name("<white>" + action.label() + " <gray>" + safe(target) + "</gray></white>")
            .lore("<gray>Click confirm to proceed.</gray>")
            .build();
    }

    public ItemStack confirmApplyItem() {
        return ItemBuilder.of("LIME_TERRACOTTA")
            .name("<green><bold>Confirm</bold></green>")
            .lore("<gray>Apply this punishment.</gray>")
            .build();
    }

    public ItemStack confirmRevokeItem() {
        return ItemBuilder.of("LIME_TERRACOTTA")
            .name("<green><bold>Confirm Revoke</bold></green>")
            .lore("<gray>Remove active punishment.</gray>")
            .lore("<gray>Counts toward ladder escalation.</gray>")
            .build();
    }

    public ItemStack confirmFalseRevokeItem() {
        return ItemBuilder.of("YELLOW_TERRACOTTA")
            .name("<yellow><bold>False Revoke</bold></yellow>")
            .lore("<gray>Remove active punishment.</gray>")
            .lore("<gray>Does <yellow>not</yellow> count toward ladder.</gray>")
            .build();
    }

    public ItemStack confirmCancelItem() {
        return ItemBuilder.of("BARRIER")
            .name("<red><bold>Cancel</bold></red>")
            .lore("<gray>Return to punish menu.</gray>")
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
        return ItemBuilder.of(settings().gui().previousMaterial())
            .name("<yellow>Previous</yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    public ItemStack nextItem(int page, int maxPage) {
        return ItemBuilder.of(settings().gui().nextMaterial())
            .name("<yellow>Next</yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .lore("<gray>Last page: <white>" + (maxPage + 1) + "</white></gray>")
            .build();
    }

    public ItemStack backItem() {
        return ItemBuilder.of(settings().gui().backMaterial())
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
        String icon = selected ? "YELLOW_STAINED_GLASS_PANE" : "GRAY_DYE";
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
        String icon = selected ? "LIME_STAINED_GLASS_PANE" : "GRAY_DYE";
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
        return ItemBuilder.of(settings().gui().emptyMaterial())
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

        ItemStack border = ItemBuilder.of(materialName)
            .name("<" + DARK + "> </" + DARK + ">")
            .build();
        this.cachedBorderMaterial = materialName;
        this.cachedBorder = border.clone();
        return border;
    }


    private String categoryIcon(PunishmentHistoryFilter filter) {
        return switch (filter) {
            case ALL -> "BOOK";
            case BANS -> "REDSTONE_BLOCK";
            case MUTES -> "NOTE_BLOCK";
            case WARNS -> "PAPER";
            case BLACKLISTS -> "BARRIER";
        };
    }

    private String statusIcon(PunishmentHistoryStatus status) {
        return switch (status) {
            case ALL -> "CLOCK";
            case ACTIVE -> "LIME_DYE";
            case PREVIOUS -> "GRAY_DYE";
        };
    }

    private String selectIcon(PunishmentType type) {
        return switch (type) {
            case BAN -> "IRON_AXE";
            case MUTE -> "NOTE_BLOCK";
            case WARN -> "PAPER";
            case KICK -> "IRON_BOOTS";
            case BLACKLIST -> "BARRIER";
        };
    }

    private String historyIcon(PunishmentRecord record) {
        if (!record.active()) {
            return "GRAY_DYE";
        }

        return switch (record.type()) {
            case BAN -> "REDSTONE_BLOCK";
            case MUTE -> "NOTE_BLOCK";
            case WARN -> "PAPER";
            case KICK -> "IRON_BOOTS";
            case BLACKLIST -> "BARRIER";
        };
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
