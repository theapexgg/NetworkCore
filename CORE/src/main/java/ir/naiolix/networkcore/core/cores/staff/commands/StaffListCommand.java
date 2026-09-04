package ir.naiolix.networkcore.core.cores.staff.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.staff.service.StaffCommunicationApiService;
import ir.naiolix.networkcore.core.cores.staff.service.StaffRosterService;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@CommandSpec(
    name = "stafflist",
    permission = "networkcore.staff.list",
    description = "Show online staff across the network.",
    senderTypes = {SenderType.ALL}
)
public final class StaffListCommand extends BaseStaffCommand {

    private final StaffRosterService roster;

    public StaffListCommand(
        NetworkCorePlugin plugin,
        Supplier<StaffSettings> settings,
        StaffCommunicationApiService service,
        StaffRosterService roster
    ) {
        super(settings, service);
        this.roster = roster;
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        Set<UUID> staffIds = this.roster.staffIds();
        Set<UUID> localOperators = localOperators();
        Collection<NetworkPlayerSnapshot> online = PlayerCore.getInstance()
            .players()
            .onlinePlayers();

        List<NetworkPlayerSnapshot> staff = online.stream()
            .filter(snapshot -> localOperators.contains(snapshot.uniqueId())
                || staffIds.contains(snapshot.uniqueId())
                || this.roster.isStaff(snapshot.uniqueId()))
            .sorted(Comparator.comparing(NetworkPlayerSnapshot::serverId)
                .thenComparing(NetworkPlayerSnapshot::name))
            .toList();

        if (staff.isEmpty()) {
            service().sendLocal(sender, settings().messages().staffListEmpty());
            return;
        }

        sendStaffList(sender, staff);
    }

    @Override
    public void help(CommandSender sender) {
        service().sendLocal(sender, settings().messages().helpStaffList());
    }

    private void sendStaffList(CommandSender sender, List<NetworkPlayerSnapshot> staff) {
        service().sendLocal(
            sender,
            settings().messages().staffListHeader(),
            Map.of("count", Integer.toString(staff.size()))
        );

        groupedByServer(staff).forEach((server, names) -> service().sendLocal(
            sender,
            settings().messages().staffListServerLine(),
            Map.of(
                "server",
                service().serverDisplayName(server),
                "count",
                Integer.toString(names.size()),
                "players",
                String.join(", ", names)
            )
        ));
    }

    private Map<String, List<String>> groupedByServer(List<NetworkPlayerSnapshot> staff) {
        Map<String, List<String>> grouped = new LinkedHashMap<>();

        for (NetworkPlayerSnapshot snapshot : staff) {
            grouped.computeIfAbsent(snapshot.serverId(), ignored -> new ArrayList<>())
                .add(displayName(snapshot));
        }

        return grouped;
    }

    private String displayName(NetworkPlayerSnapshot snapshot) {
        UtilityCore core = UtilityCore.current();

        if (core != null && core.visibility() != null
            && core.visibility().isVanished(snapshot.uniqueId())) {
            return VisibilityNames.visibleName(snapshot.uniqueId(), snapshot.name()) + " [vanished]";
        }

        return VisibilityNames.visibleName(snapshot.uniqueId(), snapshot.name());
    }

    private Set<UUID> localOperators() {
        return Bukkit.getOnlinePlayers()
            .stream()
            .filter(Player::isOp)
            .map(Player::getUniqueId)
            .collect(Collectors.toUnmodifiableSet());
    }
}
