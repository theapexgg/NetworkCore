package ir.naiolix.networkcore.velocity.hook;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;

import java.util.Optional;
import java.util.UUID;

public final class VelocityLuckPermsHook {

    private LuckPerms api;

    public void load() {
        this.api = LuckPermsProvider.get();
    }

    public boolean hasPermission(UUID uniqueId, String permission) {
        User user = user(uniqueId).orElse(null);

        if (user == null) {
            return false;
        }

        return user.getCachedData().getPermissionData().checkPermission(permission).asBoolean();
    }

    public Optional<String> prefix(UUID uniqueId) {
        User user = user(uniqueId).orElse(null);

        if (user == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(user.getCachedData().getMetaData().getPrefix());
    }

    public Optional<String> suffix(UUID uniqueId) {
        User user = user(uniqueId).orElse(null);

        if (user == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(user.getCachedData().getMetaData().getSuffix());
    }

    public LuckPerms api() {
        LuckPerms current = this.api;

        if (current == null) {
            throw new IllegalStateException("LuckPerms hook has not been loaded.");
        }

        return current;
    }

    public void shutdown() {
        this.api = null;
    }

    private Optional<User> user(UUID uniqueId) {
        LuckPerms current = this.api;

        if (current == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(current.getUserManager().getUser(uniqueId));
    }
}
