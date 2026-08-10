package ir.naiolix.networkcore.core.cores.grant;

import ir.naiolix.networkcore.configuration.settings.grant.GrantSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.grant.commands.GrantCommand;
import ir.naiolix.networkcore.core.cores.grant.commands.GrantTargetResolver;
import ir.naiolix.networkcore.core.cores.grant.menus.GrantMenuService;
import ir.naiolix.networkcore.core.cores.grant.menus.GrantRankRegistry;
import ir.naiolix.networkcore.core.cores.grant.message.GrantMessageService;
import ir.naiolix.networkcore.core.cores.grant.repository.GrantRepository;
import ir.naiolix.networkcore.core.cores.grant.service.GrantServiceImpl;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import org.bukkit.event.HandlerList;

public final class GrantCore extends Core {

    private static GrantCore instance;

    private GrantRepository repository;
    private GrantRankRegistry ranks;
    private GrantMessageService messages;
    private GrantServiceImpl service;
    private GrantMenuService menus;

    public GrantCore(CoreContext context) {
        super("grant", context);
        instance = this;
    }

    public static GrantCore getInstance() {
        GrantCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Grant core has not been initialized.");
        }

        return current;
    }

    @Override
    public CoreLoadResult load() {
        this.repository = new GrantRepository(context().database(), context().executor());
        this.repository.ensureIndexes();
        this.ranks = new GrantRankRegistry(this::settings, context().hooks().luckPerms());
        this.messages = new GrantMessageService(context().configuration());
        this.service = new GrantServiceImpl(
            context().hooks().luckPerms(),
            this.repository,
            this.ranks
        );
        this.menus = new GrantMenuService(
            context().plugin(),
            this::settings,
            this.messages,
            this.ranks
        );
        this.menus.register();
        registerCommands();
        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.menus != null) {
            HandlerList.unregisterAll(this.menus);
            this.menus = null;
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }

    public GrantServiceImpl grants() {
        return this.service;
    }

    private void registerCommands() {
        GrantSettings current = settings();
        GrantCommand command = new GrantCommand(
            context().plugin(),
            this::settings,
            this.messages,
            new GrantTargetResolver(PlayerCore.getInstance().players()),
            this.ranks,
            this.service,
            this.menus
        );
        this.menus.command(command);
        context().commands().register(
            command,
            current.commands().grantAliases(),
            current.commands().grantPermission()
        );
    }

    private GrantSettings settings() {
        return context().configuration().grantSettings();
    }
}
