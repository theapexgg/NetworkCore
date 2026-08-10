package ir.naiolix.networkcore.core.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class CoreStageEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String coreName;
    private final CoreStage stage;

    public CoreStageEvent(String coreName, CoreStage stage) {
        this.coreName = coreName;
        this.stage = stage;
    }

    public String coreName() {
        return this.coreName;
    }

    public CoreStage stage() {
        return this.stage;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
