package ir.naiolix.networkcore.hook.hooks;

import ir.naiolix.networkcore.hook.Hook;
import ir.naiolix.networkcore.hook.HookType;
import ir.naiolix.networkcore.logger.Logger;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;

import java.util.Optional;
import java.util.UUID;

public final class LuckPermsHook implements Hook {

    private final Logger logger;
    private volatile LuckPerms luckPerms;

    public LuckPermsHook(Logger logger) {
        this.logger = logger;
    }

    @Override
    public HookType type() {
        return HookType.LUCKPERMS;
    }

    @Override
    public boolean load() {
        LuckPerms resolved = Bukkit.getServicesManager().load(LuckPerms.class);

        if (resolved == null) {
            this.logger.error("LuckPerms API was not available.");
            return false;
        }

        this.luckPerms = resolved;
        this.logger.info("LuckPerms hook loaded.");
        return true;
    }

    @Override
    public void reload() {
        if (this.luckPerms == null) {
            load();
        }
    }

    @Override
    public void shutdown() {
        this.luckPerms = null;
    }

    public boolean hasPermission(UUID playerId, String permission) {
        LuckPerms current = this.luckPerms;

        if (current == null) {
            return false;
        }

        User user = current.getUserManager().getUser(playerId);

        if (user == null) {
            return false;
        }

        return user.getCachedData()
            .getPermissionData()
            .checkPermission(permission)
            .asBoolean();
    }

    public boolean isLoaded() {
        return this.luckPerms != null;
    }

    public Optional<String> prefix(UUID playerId) {
        return metadata(playerId, true);
    }

    public Optional<String> suffix(UUID playerId) {
        return metadata(playerId, false);
    }

    public LuckPerms api() {
        return requireApi();
    }

    private Optional<String> metadata(UUID playerId, boolean prefix) {
        LuckPerms current = this.luckPerms;

        if (current == null) {
            return Optional.empty();
        }

        User user = current.getUserManager().getUser(playerId);

        if (user == null) {
            return Optional.empty();
        }

        String value = prefix
            ? user.getCachedData().getMetaData().getPrefix()
            : user.getCachedData().getMetaData().getSuffix();

        return Optional.ofNullable(value);
    }

    private LuckPerms requireApi() {
        LuckPerms current = this.luckPerms;

        if (current == null) {
            throw new IllegalStateException("LuckPerms hook is not loaded.");
        }

        return current;
    }
}
