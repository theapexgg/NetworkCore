package ir.naiolix.networkcore.hook;

import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import ir.naiolix.networkcore.logger.Logger;

import java.util.EnumMap;
import java.util.Map;

public final class HookManager {

    private final Map<HookType, Hook> hooks;
    private final LuckPermsHook luckPerms;

    public HookManager(Logger logger) {
        this.hooks = new EnumMap<>(HookType.class);
        this.luckPerms = new LuckPermsHook(logger);
        this.hooks.put(this.luckPerms.type(), this.luckPerms);
    }

    public void load() {
        for (Hook hook : this.hooks.values()) {
            if (!hook.load()) {
                throw new IllegalStateException("Required hook failed: " + hook.type());
            }
        }
    }

    public void reload() {
        for (Hook hook : this.hooks.values()) {
            hook.reload();
        }
    }

    public void shutdown() {
        for (Hook hook : this.hooks.values()) {
            hook.shutdown();
        }
    }

    public LuckPermsHook luckPerms() {
        return this.luckPerms;
    }
}
