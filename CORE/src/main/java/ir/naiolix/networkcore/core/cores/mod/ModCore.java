package ir.naiolix.networkcore.core.cores.mod;

import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.mod.commands.FreezeCommand;
import ir.naiolix.networkcore.core.cores.mod.commands.InspectCommand;
import ir.naiolix.networkcore.core.cores.mod.commands.ModCommand;
import ir.naiolix.networkcore.core.cores.mod.commands.UnfreezeCommand;
import ir.naiolix.networkcore.core.cores.mod.listener.StaffModeListener;
import ir.naiolix.networkcore.core.cores.mod.message.ModMessageService;
import ir.naiolix.networkcore.core.cores.mod.menus.ModTargetMenuService;
import ir.naiolix.networkcore.core.cores.mod.service.FreezeService;
import ir.naiolix.networkcore.core.cores.mod.service.StaffModeItemService;
import ir.naiolix.networkcore.core.cores.mod.service.StaffModeService;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import org.bukkit.event.HandlerList;

public final class ModCore extends Core {

    private static ModCore instance;

    private ModMessageService messages;
    private StaffModeItemService itemService;
    private StaffModeService staffModeService;
    private FreezeService freezeService;
    private ModTargetMenuService targetMenuService;
    private StaffModeListener listener;

    public ModCore(CoreContext context) {
        super("mod", context);
        instance = this;
    }

    public static ModCore getInstance() {
        ModCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Mod core has not been initialized.");
        }

        return current;
    }

    @Override
    public CoreLoadResult load() {
        this.messages = new ModMessageService();
        this.itemService = new StaffModeItemService(
            context().plugin(),
            () -> settings().items()
        );
        this.itemService.warmup();
        this.freezeService = new FreezeService();
        this.staffModeService = new StaffModeService(
            this::settings,
            this.itemService,
            this.messages
        );
        this.targetMenuService = new ModTargetMenuService(
            context().plugin(),
            this::settings,
            this.freezeService,
            this.messages
        );
        this.listener = new StaffModeListener(
            this::settings,
            this.staffModeService,
            this.freezeService,
            this.itemService,
            this.targetMenuService,
            this.messages
        );
        context().plugin().getServer().getPluginManager().registerEvents(
            this.listener,
            context().plugin()
        );
        this.targetMenuService.register();
        registerCommands();
        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        this.itemService.warmup();
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.listener != null) {
            HandlerList.unregisterAll(this.listener);
            this.listener = null;
        }

        if (this.staffModeService != null) {
            this.staffModeService.shutdown();
            this.staffModeService = null;
        }

        if (this.targetMenuService != null) {
            HandlerList.unregisterAll(this.targetMenuService);
            this.targetMenuService = null;
        }

        if (this.freezeService != null) {
            this.freezeService.clear();
            this.freezeService = null;
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }

    private void registerCommands() {
        ModSettings current = settings();
        context().commands().register(
            new ModCommand(this::settings, this.messages, this.staffModeService),
            current.commands().modAliases(),
            current.commands().modPermission()
        );
        context().commands().register(
            new FreezeCommand(this::settings, this.messages, this.freezeService),
            current.commands().freezeAliases(),
            current.commands().freezePermission()
        );
        context().commands().register(
            new UnfreezeCommand(this::settings, this.messages, this.freezeService),
            current.commands().unfreezeAliases(),
            current.commands().freezePermission()
        );
        context().commands().register(
            new InspectCommand(this::settings, this.messages),
            current.commands().inspectAliases(),
            current.commands().inspectPermission()
        );
    }

    private ModSettings settings() {
        return context().configuration().modSettings();
    }
}
