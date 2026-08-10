package ir.naiolix.networkcore.core.cores.maintenance;

import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.maintenance.commands.MaintenanceCommand;
import ir.naiolix.networkcore.core.cores.maintenance.message.MaintenanceMessageService;
import ir.naiolix.networkcore.core.cores.maintenance.service.MaintenanceServiceImpl;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

import java.util.List;

public final class MaintenanceCore extends Core {

    private MaintenanceServiceImpl service;

    public MaintenanceCore(CoreContext context) {
        super("maintenance", context);
    }

    @Override
    public CoreLoadResult load() {
        MaintenanceMessageService messages = new MaintenanceMessageService();
        this.service = new MaintenanceServiceImpl(NetworkCore.getInstance().service());
        this.service.start();
        context().commands().register(
            new MaintenanceCommand(this.service, messages),
            List.of(),
            "networkcore.maintenance.manage"
        );
        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.service != null) {
            this.service.stop();
            this.service = null;
        }

        return CoreShutdownResult.success(name());
    }

    public MaintenanceServiceImpl maintenance() {
        MaintenanceServiceImpl current = this.service;

        if (current == null) {
            throw new IllegalStateException("Maintenance service is not available.");
        }

        return current;
    }
}
