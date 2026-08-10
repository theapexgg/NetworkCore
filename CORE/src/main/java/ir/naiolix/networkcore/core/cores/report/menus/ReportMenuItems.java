package ir.naiolix.networkcore.core.cores.report.menus;

import ir.naiolix.networkcore.api.report.ReportRecord;
import ir.naiolix.networkcore.api.report.ReportStatus;
import ir.naiolix.networkcore.configuration.settings.report.ReportSettings;
import ir.naiolix.networkcore.util.builder.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Supplier;

public final class ReportMenuItems {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("M/d/yyyy")
        .withZone(ZoneId.systemDefault());

    private final Supplier<ReportSettings> settings;

    public ReportMenuItems(Supplier<ReportSettings> settings) {
        this.settings = settings;
    }

    public void renderFrame(Inventory inventory) {
        ItemStack border = ItemBuilder.of(material(settings().gui().borderMaterial()))
            .name("<gray> </gray>")
            .build();
        int size = inventory.getSize();
        int bottom = size - 9;

        for (int slot = 0; slot < size; slot++) {
            if (slot < 9 || slot >= bottom || slot % 9 == 0 || slot % 9 == 8) {
                inventory.setItem(slot, border);
            }
        }
    }

    public ItemStack mainHeader() {
        return ItemBuilder.of(Material.SPYGLASS)
            .name("<gold><bold>Reports</bold></gold>")
            .lore("<gray>Select a report status to view.</gray>")
            .build();
    }

    public ItemStack header(ReportStatus status, int page) {
        return ItemBuilder.of(Material.SPYGLASS)
            .name("<gold><bold>"
                + display(status)
                + " Reports</bold></gold>")
            .lore("<gray>Page <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    public ItemStack status(ReportStatus status) {
        return ItemBuilder.of(statusMaterial(status))
            .name("<yellow>" + display(status) + "</yellow>")
            .lore("<gray>Open " + display(status).toLowerCase(Locale.ROOT) + " reports.</gray>")
            .build();
    }

    public ItemStack report(ReportRecord report) {
        return ItemBuilder.of(material(settings().gui().reportMaterial()))
            .name("<yellow>" + safe(report.targetName()) + "</yellow>")
            .lore("<gray>Reporter: <white>" + safe(report.reporterName()) + "</white></gray>")
            .lore("<gray>Server: <white>" + safe(report.sourceServer()) + "</white></gray>")
            .lore("<gray>Status: <yellow>" + display(report.status()) + "</yellow></gray>")
            .lore("<gray>Date: <white>"
                + DATE_FORMAT.format(report.createdAt())
                + "</white></gray>")
            .lore("<gray>Reason: <white>" + safe(report.reason()) + "</white></gray>")
            .lore("<yellow>Left click: claim</yellow>")
            .lore("<gray>Shift left: archive</gray>")
            .lore("<red>Right click: delete</red>")
            .build();
    }

    public ItemStack empty(ReportStatus status) {
        return ItemBuilder.of(Material.GRAY_DYE)
            .name("<gray>No " + display(status) + " Reports</gray>")
            .lore("<dark_gray>This category is empty.</dark_gray>")
            .build();
    }

    public ItemStack previous(int page) {
        return ItemBuilder.of(Material.ARROW)
            .name("<yellow>Previous Page</yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    public ItemStack next(int page) {
        return ItemBuilder.of(Material.ARROW)
            .name("<yellow>Next Page</yellow>")
            .lore("<gray>Current page: <white>" + (page + 1) + "</white></gray>")
            .build();
    }

    public ItemStack back() {
        return ItemBuilder.of(material(settings().gui().backMaterial()))
            .name("<yellow>Back</yellow>")
            .lore("<gray>Return to report categories.</gray>")
            .build();
    }

    private Material statusMaterial(ReportStatus status) {
        return switch (status) {
            case OPEN -> material(settings().gui().activeMaterial());
            case CLAIMED -> material(settings().gui().claimedMaterial());
            case RESOLVED, ARCHIVED -> material(settings().gui().archivedMaterial());
            case DISMISSED, DELETED -> material(settings().gui().deletedMaterial());
        };
    }

    private String display(ReportStatus status) {
        return switch (status) {
            case OPEN -> "Active";
            case CLAIMED -> "Claimed";
            case RESOLVED, ARCHIVED -> "Archived";
            case DISMISSED, DELETED -> "Deleted";
        };
    }

    private Material material(String name) {
        Material material = Material.matchMaterial(name == null ? "STONE" : name);
        return material == null ? Material.STONE : material;
    }

    private String safe(String value) {
        return value == null ? "" : value.replace("<", "\\<");
    }

    private ReportSettings settings() {
        return this.settings.get();
    }
}
