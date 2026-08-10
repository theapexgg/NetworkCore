package ir.naiolix.networkcore.core.cores.travel;

import ir.naiolix.networkcore.configuration.settings.travel.TravelCommandState;
import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.travel.commands.DeleteHomeCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.DeleteWarpCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.HomeCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.HomesCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.SetHomeCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.SetSpawnCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.SetWarpCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.SpawnCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.WarpCommand;
import ir.naiolix.networkcore.core.cores.travel.commands.WarpsCommand;
import ir.naiolix.networkcore.core.cores.travel.listener.TravelListener;
import ir.naiolix.networkcore.core.cores.travel.menu.TravelMenuService;
import ir.naiolix.networkcore.core.cores.travel.message.TravelMessageService;
import ir.naiolix.networkcore.core.cores.travel.repository.HomeRepository;
import ir.naiolix.networkcore.core.cores.travel.repository.SpawnRepository;
import ir.naiolix.networkcore.core.cores.travel.repository.WarpRepository;
import ir.naiolix.networkcore.core.cores.travel.service.TeleportService;
import ir.naiolix.networkcore.core.cores.travel.service.TravelService;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import org.bukkit.event.HandlerList;

public final class TravelCore extends Core {

    private static TravelCore instance;

    private TravelMessageService messages;
    private TeleportService teleports;
    private TravelService travel;
    private TravelMenuService menus;
    private TravelListener listener;

    public TravelCore(CoreContext context) {
        super("travel", context);
        instance = this;
    }

    public static TravelCore getInstance() {
        TravelCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Travel core has not been initialized.");
        }

        return current;
    }

    @Override
    public CoreLoadResult load() {
        HomeRepository homes = new HomeRepository(context().database(), context().executor());
        WarpRepository warps = new WarpRepository(context().database(), context().executor());
        SpawnRepository spawn = new SpawnRepository(context().database(), context().executor());
        homes.ensureIndexes();
        warps.ensureIndexes();
        this.messages = new TravelMessageService(context().configuration());
        this.teleports = new TeleportService(context().plugin(), this::settings, this.messages);
        this.travel = new TravelService(
            this::settings,
            homes,
            warps,
            spawn,
            this.teleports,
            this.messages
        );
        this.menus = new TravelMenuService(context().plugin(), this::settings, this.travel);
        this.menus.register();
        this.listener = new TravelListener(this.teleports);
        context().plugin().getServer().getPluginManager().registerEvents(
            this.listener,
            context().plugin()
        );
        registerCommands();
        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.listener != null) {
            HandlerList.unregisterAll(this.listener);
            this.listener = null;
        }

        if (this.teleports != null) {
            this.teleports.cancelAll();
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }

    public TravelService travel() {
        return this.travel;
    }

    private void registerCommands() {
        register(new HomeCommand(this::settings, this.messages, this.travel),
            settings().commands().home());
        register(new HomesCommand(this::settings, this.messages, this.travel, this.menus),
            settings().commands().homes());
        register(new SetHomeCommand(this::settings, this.messages, this.travel),
            settings().commands().setHome());
        register(new DeleteHomeCommand(this::settings, this.messages, this.travel),
            settings().commands().deleteHome());
        register(new WarpCommand(this::settings, this.messages, this.travel),
            settings().commands().warp());
        register(new WarpsCommand(this::settings, this.messages, this.travel, this.menus),
            settings().commands().warps());
        register(new SetWarpCommand(this::settings, this.messages, this.travel),
            settings().commands().setWarp());
        register(new DeleteWarpCommand(this::settings, this.messages, this.travel),
            settings().commands().deleteWarp());
        register(new SpawnCommand(this::settings, this.messages, this.travel),
            settings().commands().spawn());
        register(new SetSpawnCommand(this::settings, this.messages, this.travel),
            settings().commands().setSpawn());
    }

    private void register(AbstractCommand command, TravelCommandState state) {
        if (!state.enabled()) {
            return;
        }

        context().commands().register(command, state.aliases(), state.permission());
    }

    private TravelSettings settings() {
        return context().configuration().travelSettings();
    }
}
