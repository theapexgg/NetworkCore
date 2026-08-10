package ir.naiolix.networkcore.core.cores.staff.policy;

import ir.naiolix.networkcore.api.staff.StaffChannel;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;

import java.time.Duration;
import java.util.function.Supplier;

public final class StaffChannelPolicy {

    private final Supplier<StaffSettings> settings;

    public StaffChannelPolicy(Supplier<StaffSettings> settings) {
        this.settings = settings;
    }

    public String receivePermission(StaffChannel channel) {
        return switch (channel) {
            case STAFF -> this.settings.get().commands().receiveStaffPermission();
            case ADMIN -> this.settings.get().commands().receiveAdminPermission();
            case HELPOP -> this.settings.get().commands().receiveAlertPermission();
        };
    }

    public Duration rateLimit(StaffChannel channel) {
        return switch (channel) {
            case STAFF -> this.settings.get().channels().staffChatRateLimit();
            case ADMIN -> this.settings.get().channels().adminChatRateLimit();
            case HELPOP -> this.settings.get().channels().helpopRateLimit();
        };
    }

    public int maxMessageLength() {
        return this.settings.get().channels().maxMessageLength();
    }
}
