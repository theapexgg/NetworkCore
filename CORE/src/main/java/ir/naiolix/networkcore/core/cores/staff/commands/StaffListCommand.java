package ir.naiolix.networkcore.core.cores.staff.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.staff.service.StaffCommunicationApiService;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import net.luckperms.api.model.user.User;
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
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@CommandSpec(
    name = "stafflist",
    permission = "networkcore.staff.list",
    description = "Show online staff across the network.",
    senderTypes = {SenderType.ALL}
)
public final class StaffListCommand extends BaseStaffCommand {

    private final NetworkCorePlugin plugin;
    private final LuckPermsHook luckPerms;

    public StaffListCommand(
        NetworkCorePlugin plugin,
        Supplier<StaffSettings> settings,
        StaffCommunicationApiService service,
        LuckPermsHook luckPerms
    ) {
        super(settings, service);
        this.plugin = plugin;
        this.luckPerms = luckPerms;
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        Collection<NetworkPlayerSnapshot> online = PlayerCore.getInstance()
            .players()
            .onlinePlayers();
        Set<UUID> localOperators = localOperators();
        List<CompletableFuture<StaffCandidate>> futures = online.stream()
            .map(snapshot -> loadCandidate(snapshot, localOperators))
            .toList();
        CompletableFuture<Void> all = CompletableFuture.allOf(
            futures.toArray(CompletableFuture[]::new)
        );

        all.whenComplete((ignored, throwable) -> this.plugin.getServer().getScheduler().runTask(
            this.plugin,
            () -> sendResult(sender, futures, throwable)
        ));
    }

    @Override
    public void help(CommandSender sender) {
        service().sendLocal(sender, settings().messages().helpStaffList());
    }

    private CompletableFuture<StaffCandidate> loadCandidate(
        NetworkPlayerSnapshot snapshot,
        Set<UUID> localOperators
    ) {
        if (localOperators.contains(snapshot.uniqueId())) {
            return CompletableFuture.completedFuture(new StaffCandidate(snapshot, true));
        }

        return this.luckPerms.api()
            .getUserManager()
            .loadUser(snapshot.uniqueId())
            .thenApply(user -> new StaffCandidate(snapshot, hasStaffPermission(user)));
    }

    private void sendResult(
        CommandSender sender,
        List<CompletableFuture<StaffCandidate>> futures,
        Throwable throwable
    ) {
        if (throwable != null) {
            service().sendLocal(sender, settings().messages().error());
            return;
        }

        List<NetworkPlayerSnapshot> staff = futures.stream()
            .map(CompletableFuture::join)
            .filter(StaffCandidate::staff)
            .map(StaffCandidate::snapshot)
            .sorted(Comparator.comparing(NetworkPlayerSnapshot::serverId)
                .thenComparing(NetworkPlayerSnapshot::name))
            .toList();

        if (staff.isEmpty()) {
            service().sendLocal(sender, settings().messages().staffListEmpty());
            return;
        }

        sendStaffList(sender, staff);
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

    private boolean hasStaffPermission(User user) {
        return staffPermissions().stream()
            .anyMatch(permission -> user.getCachedData()
                .getPermissionData()
                .checkPermission(permission)
                .asBoolean());
    }

    private List<String> staffPermissions() {
        return List.of(
            settings().commands().receiveStaffPermission(),
            settings().commands().receiveAdminPermission(),
            settings().commands().receiveAlertPermission(),
            settings().commands().staffChatPermission(),
            settings().commands().adminChatPermission(),
            settings().commands().staffListPermission()
        ).stream()
            .filter(permission -> permission != null && !permission.isBlank())
            .distinct()
            .toList();
    }

    private Set<UUID> localOperators() {
        return Bukkit.getOnlinePlayers()
            .stream()
            .filter(Player::isOp)
            .map(Player::getUniqueId)
            .collect(Collectors.toUnmodifiableSet());
    }

    private record StaffCandidate(NetworkPlayerSnapshot snapshot, boolean staff) {
    }
}
