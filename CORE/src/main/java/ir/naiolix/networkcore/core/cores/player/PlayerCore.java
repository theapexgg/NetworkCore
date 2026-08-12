package ir.naiolix.networkcore.core.cores.player;

import ir.naiolix.networkcore.configuration.settings.player.PlayerProgressionSettings;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.cache.PlayerPresenceCache;
import ir.naiolix.networkcore.core.cores.player.commands.FindCommand;
import ir.naiolix.networkcore.core.cores.player.commands.GiftCardCommand;
import ir.naiolix.networkcore.core.cores.player.commands.HubCommand;
import ir.naiolix.networkcore.core.cores.player.commands.LobbyCommand;
import ir.naiolix.networkcore.core.cores.player.commands.PingCommand;
import ir.naiolix.networkcore.core.cores.player.commands.SeenCommand;
import ir.naiolix.networkcore.core.cores.player.commands.ServerCommand;
import ir.naiolix.networkcore.core.cores.player.listener.PlayerConnectionListener;
import ir.naiolix.networkcore.core.cores.player.message.PlayerMessageService;
import ir.naiolix.networkcore.core.cores.player.policy.ServerAccessPolicy;
import ir.naiolix.networkcore.core.cores.player.repository.PlayerActivityRepository;
import ir.naiolix.networkcore.core.cores.player.repository.PlayerGlobalsRepository;
import ir.naiolix.networkcore.core.cores.player.server.ServerRegistry;
import ir.naiolix.networkcore.core.cores.player.service.ApexPlayerImportService;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
import ir.naiolix.networkcore.core.cores.player.service.PlayerPresenceService;
import ir.naiolix.networkcore.core.cores.player.service.ServerHeartbeatService;
import ir.naiolix.networkcore.core.cores.player.service.ServerTransferService;
import ir.naiolix.networkcore.core.cores.player.service.TebexGiftCardService;
import ir.naiolix.networkcore.api.player.ProfileProgressionCurve;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import org.bukkit.event.HandlerList;

public final class PlayerCore extends Core {

    private static PlayerCore instance;

    private PlayerActivityRepository repository;
    private PlayerGlobalsRepository globalsRepository;
    private PlayerPresenceCache presenceCache;
    private ServerRegistry serverRegistry;
    private PlayerPresenceService presenceService;
    private ServerHeartbeatService heartbeatService;
    private PlayerNetworkApiService apiService;
    private ApexPlayerImportService importService;
    private TebexGiftCardService tebexGiftCardService;
    private ServerTransferService transferService;
    private ProfileProgressionCurve progressionCurve;
    private PlayerConnectionListener connectionListener;

    public PlayerCore(CoreContext context) {
        super("player", context);
        instance = this;
    }

    public static PlayerCore getInstance() {
        PlayerCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Player core has not been initialized.");
        }

        return current;
    }

    @Override
    public CoreLoadResult load() {
        PlayerSettings settings = settings();
        this.progressionCurve = createCurve(settings.progression());
        this.repository = new PlayerActivityRepository(
            context().database(),
            context().executor(),
            this.progressionCurve
        );
        this.repository.ensureIndexes();
        this.globalsRepository = new PlayerGlobalsRepository(
            context().database(),
            context().executor(),
            this.progressionCurve
        );
        this.globalsRepository.ensureIndexes();
        this.presenceCache = new PlayerPresenceCache();
        this.serverRegistry = new ServerRegistry(settings.network());
        PlayerMessageService messages = new PlayerMessageService(context().configuration());
        ServerAccessPolicy accessPolicy = new ServerAccessPolicy(this::settings);
        this.apiService = new PlayerNetworkApiService(
            this.presenceCache,
            this.repository,
            this.globalsRepository,
            () -> this.progressionCurve
        );
        this.importService = new ApexPlayerImportService(
            context().database(),
            this.repository,
            context().executor(),
            context().logger()
        );
        this.tebexGiftCardService = new TebexGiftCardService(
            context().plugin(),
            this.apiService,
            () -> settings().tebex()
        );
        this.transferService = new ServerTransferService(
            NetworkCore.getInstance().service(),
            this.serverRegistry,
            this.apiService
        );
        this.presenceService = new PlayerPresenceService(
            NetworkCore.getInstance().service(),
            this.presenceCache,
            this.repository,
            this.serverRegistry,
            this::settings,
            context().logger()
        );
        this.heartbeatService = new ServerHeartbeatService(
            context().plugin(),
            NetworkCore.getInstance().service(),
            this.presenceCache,
            this::settings
        );
        registerListeners();
        registerCommands(messages, this.transferService, accessPolicy);
        this.presenceService.start();
        this.heartbeatService.start();

        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        PlayerSettings settings = settings();
        this.serverRegistry.reconfigure(settings.network());
        this.progressionCurve = createCurve(settings.progression());
        this.repository.reconfigure(this.progressionCurve);
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.heartbeatService != null) {
            this.heartbeatService.stop();
        }

        if (this.presenceService != null) {
            this.presenceService.stop();
        }

        if (this.connectionListener != null) {
            HandlerList.unregisterAll(this.connectionListener);
            this.connectionListener = null;
        }

        if (this.serverRegistry != null) {
            this.serverRegistry.clear();
        }

        this.transferService = null;
        instance = null;
        return CoreShutdownResult.success(name());
    }

    public PlayerNetworkApiService players() {
        return this.apiService;
    }

    public PlayerPresenceService presence() {
        return this.presenceService;
    }

    public ApexPlayerImportService imports() {
        return this.importService;
    }

    public TebexGiftCardService tebexGiftCards() {
        return this.tebexGiftCardService;
    }

    public ServerRegistry servers() {
        return this.serverRegistry;
    }

    public ServerTransferService transfers() {
        return this.transferService;
    }

    public String hubServer() {
        return settings().network().hubServer();
    }

    private ProfileProgressionCurve createCurve(PlayerProgressionSettings settings) {
        ProfileProgressionCurve curve = new ProfileProgressionCurve();
        curve.configure(
            settings.xpPerLevelEarly(),
            settings.xpPerLevelMid(),
            settings.xpPerLevelLate(),
            settings.xpPerLevelLateGrowthEvery(),
            settings.xpPerLevelLateGrowthAmount(),
            settings.xpPerLevelCenturyBonus()
        );
        curve.configureGrantPolicy(
            settings.scaleAt100Plus(),
            settings.passiveDisabledAt100Plus()
        );
        return curve;
    }

    private void registerListeners() {
        this.connectionListener = new PlayerConnectionListener(this.presenceService);
        context().plugin().getServer().getPluginManager().registerEvents(
            this.connectionListener,
            context().plugin()
        );
    }

    private void registerCommands(
        PlayerMessageService messages,
        ServerTransferService transferService,
        ServerAccessPolicy accessPolicy
    ) {
        PlayerSettings settings = settings();
        context().commands().register(
            new HubCommand(this::settings, messages, transferService),
            settings.commands().hubAliases(),
            settings.commands().hubPermission()
        );
        context().commands().register(
            new LobbyCommand(this::settings, messages, transferService),
            settings.commands().lobbyAliases(),
            settings.commands().lobbyPermission()
        );
        context().commands().register(
            new ServerCommand(
                this::settings,
                messages,
                transferService,
                this.serverRegistry,
                accessPolicy
            ),
            settings.commands().serverAliases(),
            settings.commands().serverPermission()
        );
        context().commands().register(
            new FindCommand(context().plugin(), this::settings, messages, this.apiService),
            settings.commands().findAliases(),
            settings.commands().findPermission()
        );
        context().commands().register(
            new SeenCommand(context().plugin(), this::settings, messages, this.apiService),
            settings.commands().seenAliases(),
            settings.commands().seenPermission()
        );
        context().commands().register(
            new PingCommand(this::settings, messages),
            settings.commands().pingAliases(),
            settings.commands().pingPermission()
        );
        if (settings.tebex().enabled()) {
            context().commands().register(
                new GiftCardCommand(
                    context().plugin(),
                    this::settings,
                    messages,
                    this.apiService,
                    this.tebexGiftCardService
                ),
                settings.tebex().giftcardAliases(),
                settings.tebex().giftcardPermission()
            );
        }
    }

    private PlayerSettings settings() {
        return context().configuration().playerSettings();
    }
}
