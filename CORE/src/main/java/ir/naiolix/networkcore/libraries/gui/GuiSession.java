package ir.naiolix.networkcore.libraries.gui;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.EnumSet;
import java.util.Set;

public final class GuiSession {

    private final Player viewer;
    private final Inventory inventory;
    private final GuiTemplateKey templateKey;
    private final EnumSet<GuiDirtyFlag> dirty;
    private int currentPage;

    GuiSession(Player viewer, Inventory inventory, GuiTemplateKey templateKey) {
        this.viewer = viewer;
        this.inventory = inventory;
        this.templateKey = templateKey;
        this.dirty = EnumSet.noneOf(GuiDirtyFlag.class);
    }

    public Player viewer() {
        return this.viewer;
    }

    public Inventory inventory() {
        return this.inventory;
    }

    public GuiTemplateKey templateKey() {
        return this.templateKey;
    }

    public int currentPage() {
        return this.currentPage;
    }

    public void currentPage(int currentPage) {
        this.currentPage = Math.max(0, currentPage);
        markDirty(GuiDirtyFlag.CONTENT);
        markDirty(GuiDirtyFlag.NAVIGATION);
    }

    public void markDirty(GuiDirtyFlag flag) {
        this.dirty.add(flag);
    }

    public Set<GuiDirtyFlag> consumeDirty() {
        EnumSet<GuiDirtyFlag> snapshot = EnumSet.copyOf(this.dirty);
        this.dirty.clear();
        return snapshot;
    }
}
