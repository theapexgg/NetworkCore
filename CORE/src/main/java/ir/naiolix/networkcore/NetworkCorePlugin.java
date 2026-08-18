package ir.naiolix.networkcore;

import ir.naiolix.networkcore.api.NetworkCoreAPI;
import ir.naiolix.networkcore.api.NetworkCoreServices;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.configuration.ConfigurationManager;
import ir.naiolix.networkcore.configuration.settings.GlobalSettings;
import ir.naiolix.networkcore.core.CoreManager;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.chat.ChatCore;
import ir.naiolix.networkcore.core.cores.grant.GrantCore;
import ir.naiolix.networkcore.core.cores.friends.FriendsCore;
import ir.naiolix.networkcore.core.cores.admin.NetworkAdminCore;
import ir.naiolix.networkcore.core.cores.maintenance.MaintenanceCore;
import ir.naiolix.networkcore.core.cores.messaging.MessagingCore;
import ir.naiolix.networkcore.core.cores.mod.ModCore;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.punishment.PunishmentCore;
import ir.naiolix.networkcore.core.cores.report.ReportCore;
import ir.naiolix.networkcore.core.cores.staff.StaffCore;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.core.cores.travel.TravelCore;
import ir.naiolix.networkcore.core.registry.CoreRegistration;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.hook.HookManager;
import ir.naiolix.networkcore.libraries.command.permission.LuckPermsCommandPermissionService;
import ir.naiolix.networkcore.libraries.command.registration.CommandRegistry;
import ir.naiolix.networkcore.libraries.gui.GuiSessionManager;
import ir.naiolix.networkcore.libraries.gui.GuiTemplateRegistry;
import ir.naiolix.networkcore.logger.Logger;
import ir.naiolix.networkcore.util.frequency.FrequencyService;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;

import ir.naiolix.networkcore.core.dependency.CoreDependency;

import java.util.Set;

public final class NetworkCorePlugin extends JavaPlugin {

    private static NetworkCorePlugin instance;

    private final Logger logger;
    private ConfigurationManager configurationManager;
    private TaskExecutor taskExecutor;
    private DatabaseManager databaseManager;
    private HookManager hookManager;
    private FrequencyService frequencyService;
    private CommandRegistry commandRegistry;
    private GuiTemplateRegistry guiTemplateRegistry;
    private GuiSessionManager guiSessionManager;
    private CoreManager coreManager;
    private PlayerCore playerCore;
    private MessagingCore messagingCore;
    private PunishmentCore punishmentCore;
    private ChatCore chatCore;
    private StaffCore staffCore;
    private FriendsCore friendsCore;
    private GrantCore grantCore;
    private NetworkAdminCore networkAdminCore;
    private ReportCore reportCore;
    private MaintenanceCore maintenanceCore;
    private ModCore modCore;
    private UtilityCore utilityCore;
    private TravelCore travelCore;
    private NetworkCore networkCore;
    private NetworkCoreServices apiServices;

    public NetworkCorePlugin() {
        instance = this;
        this.logger = new Logger();
    }

    public static NetworkCorePlugin getInstance() {
        NetworkCorePlugin current = instance;

        if (current == null) {
            throw new IllegalStateException("NetworkCore plugin has not been constructed.");
        }

        return current;
    }

    @Override
    public void onLoad() {
        instance = this;
        this.logger.info("Loading NetworkCore 1.0-Beta.");
    }

    @Override
    public void onEnable() {
        instance = this;

        try {
            initializeRuntime();
            publishLifecycle("STARTED");
            this.logger.info("NetworkCore enabled on {}.", localServerId());
        } catch (RuntimeException exception) {
            this.logger.error("NetworkCore failed to enable.");
            this.logger.print(exception);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        publishLifecycle("STOPPING");
        uninstallApi();
        shutdownInterfaces();

        if (this.coreManager != null) {
            this.coreManager.shutdown();
        }

        if (this.databaseManager != null) {
            this.databaseManager.shutdown();
        }

        if (this.hookManager != null) {
            this.hookManager.shutdown();
        }

        if (this.frequencyService != null) {
            this.frequencyService.clear();
        }

        if (this.taskExecutor != null && this.configurationManager != null) {
            this.taskExecutor.shutdown(
                this.configurationManager.globalSettings().executor().shutdownTimeout()
            );
        }

        instance = null;
        this.logger.info("NetworkCore disabled.");
    }

    public ConfigurationManager configuration() {
        return this.configurationManager;
    }

    public void reload() {
        ConfigurationManager configuration = this.configurationManager;
        GlobalSettings previous = configuration.globalSettings();
        configuration.reload();
        GlobalSettings updated = configuration.globalSettings();

        this.frequencyService.reconfigure(updated.frequency());
        this.hookManager.reload();
        this.coreManager.reload();

        if (!previous.mongo().equals(updated.mongo())) {
            this.logger.warning("MongoDB settings changed and require a restart to apply.");
        }

        if (!previous.executor().equals(updated.executor())) {
            this.logger.warning("Executor settings changed and require a restart to apply.");
        }
    }

    private void initializeRuntime() {
        this.configurationManager = new ConfigurationManager(this);
        this.configurationManager.load();
        GlobalSettings settings = this.configurationManager.globalSettings();

        initializeInfrastructure(settings);
        initializeInterfaces();
        initializeCores();
    }

    private void initializeInfrastructure(GlobalSettings settings) {
        this.taskExecutor = new TaskExecutor(
            "NetworkCore",
            settings.executor().workerThreads(),
            settings.executor().workerQueueCapacity(),
            settings.executor().schedulerThreads()
        );
        this.databaseManager = new DatabaseManager(
            settings.mongo(),
            this.taskExecutor,
            this.logger
        );
        this.databaseManager.start();

        this.hookManager = new HookManager(this.logger);
        this.hookManager.load();
        this.frequencyService = new FrequencyService(settings.frequency());
    }

    private void initializeInterfaces() {
        LuckPermsCommandPermissionService permissions =
            new LuckPermsCommandPermissionService(this.hookManager.luckPerms());
        this.commandRegistry = new CommandRegistry(this, permissions, this.logger);
        this.guiTemplateRegistry = new GuiTemplateRegistry();
        this.guiSessionManager = new GuiSessionManager(this, this.guiTemplateRegistry);
        this.guiSessionManager.register();
    }

    private void initializeCores() {
        CoreContext context = new CoreContext(
            this,
            this.configurationManager,
            this.taskExecutor,
            this.databaseManager,
            this.hookManager,
            this.frequencyService,
            this.commandRegistry,
            this.guiTemplateRegistry,
            this.guiSessionManager,
            this.logger
        );
        this.networkCore = new NetworkCore(context);
        this.playerCore = new PlayerCore(context);
        this.punishmentCore = new PunishmentCore(context);
        this.chatCore = new ChatCore(context);
        this.messagingCore = new MessagingCore(context);
        this.staffCore = new StaffCore(context);
        this.friendsCore = new FriendsCore(context);
        this.grantCore = new GrantCore(context);
        this.reportCore = new ReportCore(context);
        this.networkAdminCore = new NetworkAdminCore(context);
        this.maintenanceCore = new MaintenanceCore(context);
        this.modCore = new ModCore(context);
        this.utilityCore = new UtilityCore(context);
        this.travelCore = new TravelCore(context);
        this.coreManager = new CoreManager(this.logger);
        this.coreManager.register(new CoreRegistration(this.networkCore, Set.of()));
        this.coreManager.register(new CoreRegistration(
            this.playerCore,
            Set.of(new CoreDependency("network", true))
        ));
        this.coreManager.register(new CoreRegistration(
            this.punishmentCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.chatCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true),
                new CoreDependency("punishment", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.messagingCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true),
                new CoreDependency("punishment", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.staffCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.friendsCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.grantCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.reportCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true),
                new CoreDependency("staff", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.networkAdminCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true),
                new CoreDependency("staff", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.maintenanceCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.utilityCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.travelCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true)
            )
        ));
        this.coreManager.register(new CoreRegistration(
            this.modCore,
            Set.of(
                new CoreDependency("network", true),
                new CoreDependency("player", true),
                new CoreDependency("staff", true)
            )
        ));
        this.coreManager.load();

        this.apiServices = new NetworkCoreServices(
            this.networkCore.service(),
            this.playerCore.players(),
            this.playerCore.servers(),
            this.messagingCore.messaging(),
            this.staffCore.staff(),
            this.punishmentCore.punishments(),
            this.grantCore.grants(),
            this.reportCore.reports(),
            this.maintenanceCore.maintenance()
        );
        NetworkCoreAPI.install(this.apiServices);
    }

    private void publishLifecycle(String status) {
        NetworkCore current = this.networkCore;

        if (current != null) {
            current.publishLifecycle(status);
        }
    }

    private void uninstallApi() {
        NetworkCoreServices services = this.apiServices;
        this.apiServices = null;
        this.networkCore = null;
        this.playerCore = null;
        this.messagingCore = null;
        this.punishmentCore = null;
        this.chatCore = null;
        this.staffCore = null;
        this.friendsCore = null;
        this.grantCore = null;
        this.networkAdminCore = null;
        this.reportCore = null;
        this.maintenanceCore = null;
        this.modCore = null;
        this.utilityCore = null;
        this.travelCore = null;

        if (services != null) {
            NetworkCoreAPI.uninstall(services);
        }
    }

    private void shutdownInterfaces() {
        if (this.commandRegistry != null) {
            this.commandRegistry.unregisterAll();
        }

        if (this.guiSessionManager != null) {
            this.guiSessionManager.closeAll();
            HandlerList.unregisterAll(this.guiSessionManager);
        }

        if (this.guiTemplateRegistry != null) {
            this.guiTemplateRegistry.clear();
        }
    }

    private String localServerId() {
        return this.configurationManager.networkSettings().bus().localIdentity().nodeId();
    }
}
