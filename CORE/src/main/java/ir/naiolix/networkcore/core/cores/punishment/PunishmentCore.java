package ir.naiolix.networkcore.core.cores.punishment;

import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.common.punishment.BlacklistRedisStore;
import ir.naiolix.networkcore.common.network.RedisBusSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.punishment.cache.ActivePunishmentCache;
import ir.naiolix.networkcore.core.cores.punishment.commands.BanCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.BlacklistCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.CommandTargetResolver;
import ir.naiolix.networkcore.core.cores.punishment.commands.HistoryCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.KickCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.MuteCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.PunishCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.PunishmentsCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.StaffHistoryCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.TempBanCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.TempMuteCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.UnbanCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.UnblacklistCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.UnmuteCommand;
import ir.naiolix.networkcore.core.cores.punishment.commands.WarnCommand;
import ir.naiolix.networkcore.core.cores.punishment.listener.PunishmentListener;
import ir.naiolix.networkcore.core.cores.punishment.menus.PunishmentMenuService;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.repository.PunishmentRepository;
import ir.naiolix.networkcore.core.cores.punishment.service.LocalPunishmentEnforcementService;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentMuteQueryService;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import org.bukkit.event.HandlerList;

public final class PunishmentCore extends Core {

    private static PunishmentCore instance;

    private PunishmentRepository repository;
    private ActivePunishmentCache cache;
    private PunishmentMessageService messages;
    private PunishmentServiceImpl service;
    private PunishmentMenuService menus;
    private PunishmentMuteQueryService muteQuery;
    private PunishmentListener listener;
    private BlacklistRedisStore blacklistStore;

    public PunishmentCore(CoreContext context) {
        super("punishment", context);
        instance = this;
    }

    public static PunishmentCore getInstance() {
        PunishmentCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Punishment core has not been initialized.");
        }

        return current;
    }

    @Override
    public CoreLoadResult load() {
        this.repository = new PunishmentRepository(context().database(), context().executor());
        this.repository.ensureIndexes();
        this.cache = new ActivePunishmentCache();
        this.messages = new PunishmentMessageService(context().configuration());
        LocalPunishmentEnforcementService enforcement = new LocalPunishmentEnforcementService(
            context().plugin(),
            this.cache,
            this::settings,
            this.messages
        );
        this.muteQuery = new PunishmentMuteQueryService(enforcement);
        this.blacklistStore = openBlacklistStore();
        this.service = new PunishmentServiceImpl(
            NetworkCore.getInstance().service(),
            this.repository,
            this.cache,
            enforcement,
            this.blacklistStore
        );
        this.service.start();
        this.menus = new PunishmentMenuService(
            context().plugin(),
            this::settings,
            this.messages,
            this.service
        );
        this.menus.register();
        registerListener();
        registerCommands();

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

        if (this.listener != null) {
            HandlerList.unregisterAll(this.listener);
            this.listener = null;
        }

        if (this.menus != null) {
            HandlerList.unregisterAll(this.menus);
            this.menus = null;
        }

        if (this.cache != null) {
            this.cache.clear();
        }

        if (this.blacklistStore != null) {
            this.blacklistStore.close();
            this.blacklistStore = null;
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }

    public PunishmentServiceImpl punishments() {
        return this.service;
    }

    public PunishmentMuteQueryService muteQuery() {
        return this.muteQuery;
    }

    private void registerListener() {
        this.listener = new PunishmentListener(
            context().plugin(),
            this.service,
            this::settings,
            this.messages
        );
        context().plugin().getServer().getPluginManager().registerEvents(
            this.listener,
            context().plugin()
        );
    }

    private void registerCommands() {
        if (apexOwnsStaffCommands()) {
            context().logger().info(
                "ApexCore is on this realm. Staff /punish /unmute /punishments stay on Apex. NetworkCore is the bus."
            );
            return;
        }

        PunishmentSettings current = settings();
        CommandTargetResolver resolver = new CommandTargetResolver(
            PlayerCore.getInstance().players()
        );
        context().commands().register(
            new BanCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver,
                this.menus
            ),
            current.commands().banAliases(),
            current.commands().banPermission()
        );
        context().commands().register(
            new TempBanCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver
            ),
            current.commands().tempBanAliases(),
            current.commands().tempBanPermission()
        );
        context().commands().register(
            new UnbanCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver
            ),
            current.commands().unbanAliases(),
            current.commands().unbanPermission()
        );
        context().commands().register(
            new MuteCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver,
                this.menus
            ),
            current.commands().muteAliases(),
            current.commands().mutePermission()
        );
        context().commands().register(
            new TempMuteCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver
            ),
            current.commands().tempMuteAliases(),
            current.commands().tempMutePermission()
        );
        context().commands().register(
            new UnmuteCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver
            ),
            current.commands().unmuteAliases(),
            current.commands().unmutePermission()
        );
        context().commands().register(
            new WarnCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver
            ),
            current.commands().warnAliases(),
            current.commands().warnPermission()
        );
        context().commands().register(
            new KickCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver
            ),
            current.commands().kickAliases(),
            current.commands().kickPermission()
        );
        context().commands().register(
            new BlacklistCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver
            ),
            current.commands().blacklistAliases(),
            current.commands().blacklistPermission()
        );
        context().commands().register(
            new UnblacklistCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver
            ),
            current.commands().unblacklistAliases(),
            current.commands().unblacklistPermission()
        );
        context().commands().register(
            new HistoryCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver,
                this.menus
            ),
            current.commands().historyAliases(),
            current.commands().historyPermission()
        );
        context().commands().register(
            new PunishmentsCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.service,
                resolver,
                this.menus
            ),
            current.commands().punishmentsAliases(),
            current.commands().punishmentsPermission()
        );
        context().commands().register(
            new PunishCommand(
                context().plugin(),
                this::settings,
                this.messages,
                resolver,
                this.menus
            ),
            current.commands().punishAliases(),
            current.commands().punishPermission()
        );
        context().commands().register(
            new StaffHistoryCommand(
                context().plugin(),
                this::settings,
                this.messages,
                resolver,
                this.menus
            ),
            current.commands().staffHistoryAliases(),
            current.commands().staffHistoryPermission()
        );
    }

    private PunishmentSettings settings() {
        return context().configuration().punishmentSettings();
    }

    private boolean apexOwnsStaffCommands() {
        return context().plugin().getServer().getPluginManager().getPlugin("ApexCore") != null;
    }

    private BlacklistRedisStore openBlacklistStore() {
        RedisBusSettings bus = context().configuration().networkSettings().bus();
        try {
            return new BlacklistRedisStore(bus.redisUri(), bus.namespace());
        } catch (RuntimeException exception) {
            context().logger().warning(
                "Could not open the Redis blacklist index. Proxy kicks will stay RAM-only."
            );
            return null;
        }
    }
}
