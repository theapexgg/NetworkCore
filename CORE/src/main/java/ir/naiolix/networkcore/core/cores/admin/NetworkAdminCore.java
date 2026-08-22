package ir.naiolix.networkcore.core.cores.admin;

import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.admin.commands.CoreAdminCommand;
import ir.naiolix.networkcore.core.cores.admin.commands.NetworkAdminCommand;
import ir.naiolix.networkcore.core.cores.admin.commands.NetworkBroadcastCommand;
import ir.naiolix.networkcore.core.cores.admin.commands.NetworkSendAllCommand;
import ir.naiolix.networkcore.core.cores.admin.commands.NetworkSendCommand;
import ir.naiolix.networkcore.core.cores.admin.service.NetworkBroadcastService;
import ir.naiolix.networkcore.core.cores.admin.service.NetworkSendService;
import ir.naiolix.networkcore.configuration.files.NetworkFile;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

import java.util.LinkedHashSet;
import java.util.List;

public final class NetworkAdminCore extends Core {

    private NetworkBroadcastService broadcasts;
    private NetworkSendService sends;

    public NetworkAdminCore(CoreContext context) {
        super("admin", context);
    }

    @Override
    public CoreLoadResult load() {
        this.broadcasts = new NetworkBroadcastService(
            context().plugin(),
            NetworkCore.getInstance().service()
        );
        this.broadcasts.start();
        this.sends = new NetworkSendService(
            context().plugin(),
            NetworkCore.getInstance().service()
        );
        this.sends.start();
        context().commands().register(
            new NetworkAdminCommand(
                context().plugin(),
                NetworkCore.getInstance().service(),
                this.broadcasts,
                this.sends
            ),
            List.of()
        );
        context().commands().register(
            new NetworkBroadcastCommand(this.broadcasts),
            broadcastAliases(),
            NetworkFile.COMMANDS.BROADCAST_PERMISSION
        );
        context().commands().register(
            new NetworkSendCommand(this.sends),
            NetworkFile.COMMANDS.SEND_ALIASES,
            NetworkFile.COMMANDS.SEND_PERMISSION
        );
        context().commands().register(
            new NetworkSendAllCommand(NetworkCore.getInstance().service()),
            NetworkFile.COMMANDS.SENDALL_ALIASES,
            NetworkFile.COMMANDS.SENDALL_PERMISSION
        );
        context().commands().register(new CoreAdminCommand(context().plugin()), List.of());
        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.sends != null) {
            this.sends.stop();
            this.sends = null;
        }

        if (this.broadcasts != null) {
            this.broadcasts.stop();
            this.broadcasts = null;
        }

        return CoreShutdownResult.success(name());
    }

    private static List<String> broadcastAliases() {
        LinkedHashSet<String> aliases = new LinkedHashSet<>();
        aliases.add("bc");
        List<String> configured = NetworkFile.COMMANDS.BROADCAST_ALIASES;
        if (configured != null) {
            for (String alias : configured) {
                if (alias != null && !alias.isBlank()) {
                    aliases.add(alias.trim());
                }
            }
        }
        return List.copyOf(aliases);
    }
}
