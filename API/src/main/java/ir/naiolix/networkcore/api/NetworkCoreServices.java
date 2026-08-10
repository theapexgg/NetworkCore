package ir.naiolix.networkcore.api;

import ir.naiolix.networkcore.api.friends.FriendsService;
import ir.naiolix.networkcore.api.friends.UnavailableFriendsService;
import ir.naiolix.networkcore.api.grant.GrantService;
import ir.naiolix.networkcore.api.grant.UnavailableGrantService;
import ir.naiolix.networkcore.api.maintenance.MaintenanceService;
import ir.naiolix.networkcore.api.maintenance.UnavailableMaintenanceService;
import ir.naiolix.networkcore.api.messaging.MessagingService;
import ir.naiolix.networkcore.api.messaging.UnavailableMessagingService;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.player.PlayerNetworkService;
import ir.naiolix.networkcore.api.punishment.PunishmentService;
import ir.naiolix.networkcore.api.punishment.UnavailablePunishmentService;
import ir.naiolix.networkcore.api.player.UnavailablePlayerNetworkService;
import ir.naiolix.networkcore.api.report.ReportService;
import ir.naiolix.networkcore.api.report.UnavailableReportService;
import ir.naiolix.networkcore.api.server.NetworkServerService;
import ir.naiolix.networkcore.api.server.UnavailableNetworkServerService;
import ir.naiolix.networkcore.api.staff.StaffCommunicationService;
import ir.naiolix.networkcore.api.staff.UnavailableStaffCommunicationService;

public record NetworkCoreServices(
    NetworkService network,
    PlayerNetworkService players,
    NetworkServerService servers,
    MessagingService messaging,
    StaffCommunicationService staff,
    PunishmentService punishments,
    GrantService grants,
    ReportService reports,
    MaintenanceService maintenance,
    FriendsService friends
) {

    public NetworkCoreServices(NetworkService network) {
        this(
            network,
            UnavailablePlayerNetworkService.INSTANCE,
            UnavailableNetworkServerService.INSTANCE,
            UnavailableMessagingService.INSTANCE,
            UnavailableStaffCommunicationService.INSTANCE,
            UnavailablePunishmentService.INSTANCE,
            UnavailableGrantService.INSTANCE,
            UnavailableReportService.INSTANCE,
            UnavailableMaintenanceService.INSTANCE,
            UnavailableFriendsService.INSTANCE
        );
    }

    public NetworkCoreServices(
        NetworkService network,
        PlayerNetworkService players,
        NetworkServerService servers
    ) {
        this(
            network,
            players,
            servers,
            UnavailableMessagingService.INSTANCE,
            UnavailableStaffCommunicationService.INSTANCE,
            UnavailablePunishmentService.INSTANCE,
            UnavailableGrantService.INSTANCE,
            UnavailableReportService.INSTANCE,
            UnavailableMaintenanceService.INSTANCE,
            UnavailableFriendsService.INSTANCE
        );
    }

    public NetworkCoreServices {
        if (network == null) {
            throw new IllegalArgumentException("network cannot be null");
        }

        if (players == null) {
            throw new IllegalArgumentException("players cannot be null");
        }

        if (servers == null) {
            throw new IllegalArgumentException("servers cannot be null");
        }

        if (messaging == null) {
            throw new IllegalArgumentException("messaging cannot be null");
        }

        if (staff == null) {
            throw new IllegalArgumentException("staff cannot be null");
        }

        if (punishments == null) {
            throw new IllegalArgumentException("punishments cannot be null");
        }

        if (grants == null) {
            throw new IllegalArgumentException("grants cannot be null");
        }

        if (reports == null) {
            throw new IllegalArgumentException("reports cannot be null");
        }

        if (maintenance == null) {
            throw new IllegalArgumentException("maintenance cannot be null");
        }

        if (friends == null) {
            throw new IllegalArgumentException("friends cannot be null");
        }
    }
}
