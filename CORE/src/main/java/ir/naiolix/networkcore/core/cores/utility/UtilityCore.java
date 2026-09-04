package ir.naiolix.networkcore.core.cores.utility;

import ir.naiolix.networkcore.configuration.settings.utility.UtilityCommandState;
import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.utility.commands.BackCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.SuicideCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.RealNameCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.PersonalWeatherCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.PersonalTimeCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.NickOffCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.NickCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.MoreCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.ItemCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.InvSeeCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.GiveCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.ExtinguishCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.ExpCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.EnchantCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.BurnCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.AfkCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.JoinNotifyCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.ClearInventoryCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.DayCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.EnderChestCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.FeedCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.FlySpeedCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.FlyCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.GameModeCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.GmaCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.GmcCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.GmsCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.GmspCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.GodCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.HatCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.HealCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.ListCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.NearCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.NightCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.RepairCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.SpeedCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.TeleportCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.TeleportHereCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.TimeCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.TopCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.WalkSpeedCommand;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityService;
import ir.naiolix.networkcore.core.cores.utility.visibility.disguise.DisguiseRankProvider;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityListener;
import ir.naiolix.networkcore.core.cores.utility.visibility.menu.VisibilityMenuService;
import ir.naiolix.networkcore.core.cores.utility.visibility.placeholder.VisibilityPlaceholderExpansion;
import ir.naiolix.networkcore.core.cores.utility.visibility.repository.VisibilityRepository;
import ir.naiolix.networkcore.core.cores.utility.commands.DisguiseCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.VanishCommand;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.utility.commands.WeatherCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.WhoisCommand;
import ir.naiolix.networkcore.core.cores.utility.commands.WorkbenchCommand;
import ir.naiolix.networkcore.core.cores.utility.listener.UtilityListener;
import ir.naiolix.networkcore.core.cores.utility.menus.InvSeeMenuService;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.BackService;
import ir.naiolix.networkcore.core.cores.utility.service.NickService;
import ir.naiolix.networkcore.core.cores.utility.service.AfkService;
import ir.naiolix.networkcore.core.cores.utility.service.GodModeService;
import ir.naiolix.networkcore.core.cores.utility.service.JoinNotifyService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;

public final class UtilityCore extends Core {

    private static UtilityCore instance;

    private UtilityMessageService messages;
    private UtilityTargetResolver targets;
    private GodModeService godMode;
    private BackService back;
    private AfkService afk;
    private JoinNotifyService joinNotify;
    private NickService nick;
    private InvSeeMenuService invSeeMenus;
    private VisibilityService visibility;
    private DisguiseRankProvider disguiseRanks;
    private VisibilityRepository visibilityRepository;
    private VisibilityMenuService visibilityMenus;
    private VisibilityListener visibilityListener;
    private VisibilityPlaceholderExpansion visibilityPlaceholders;
    private UtilityListener listener;

    public UtilityCore(CoreContext context) {
        super("utilities", context);
        instance = this;
    }

    public static UtilityCore getInstance() {
        UtilityCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Utility core has not been initialized.");
        }

        return current;
    }

    public static UtilityCore current() {
        return instance;
    }

    @Override
    public CoreLoadResult load() {
        this.messages = new UtilityMessageService(context().configuration());
        this.targets = new UtilityTargetResolver();
        this.godMode = new GodModeService();
        this.back = new BackService();
        this.afk = new AfkService();
        this.joinNotify = new JoinNotifyService();
        this.nick = new NickService();
        this.invSeeMenus = new InvSeeMenuService(context().plugin());
        this.invSeeMenus.register();
        this.visibilityRepository = new VisibilityRepository(
            context().database(),
            context().executor()
        );
        this.disguiseRanks = new DisguiseRankProvider(
            context().hooks().luckPerms(),
            context().executor()
        );
        this.visibility = new VisibilityService(
            context().plugin(),
            NetworkCore.getInstance().service(),
            this.visibilityRepository,
            this.disguiseRanks
        );
        this.visibility.start();
        registerVisibilityPlaceholders();
        this.visibilityMenus = new VisibilityMenuService(
            context().plugin(),
            this::settings,
            this.messages,
            this.visibility,
            this.disguiseRanks
        );
        this.visibilityMenus.register();
        this.visibilityListener = new VisibilityListener(
            context().plugin(),
            this.visibility,
            this.joinNotify,
            this::settings
        );
        context().plugin().getServer().getPluginManager().registerEvents(
            this.visibilityListener,
            context().plugin()
        );
        this.listener = new UtilityListener(
            this::settings,
            this.godMode,
            this.back,
            this.afk,
            this.joinNotify
        );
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

        if (this.invSeeMenus != null) {
            HandlerList.unregisterAll(this.invSeeMenus);
            this.invSeeMenus = null;
        }

        if (this.visibilityListener != null) {
            HandlerList.unregisterAll(this.visibilityListener);
            this.visibilityListener = null;
        }

        if (this.visibilityMenus != null) {
            HandlerList.unregisterAll(this.visibilityMenus);
            this.visibilityMenus = null;
        }

        if (this.visibilityPlaceholders != null) {
            this.visibilityPlaceholders.unregister();
            this.visibilityPlaceholders = null;
        }

        if (this.visibility != null) {
            this.visibility.stop();
            this.visibility = null;
        }

        if (this.godMode != null) {
            this.godMode.clearAll();
        }

        if (this.back != null) {
            this.back.clearAll();
        }

        if (this.afk != null) {
            this.afk.clearAll();
        }

        if (this.joinNotify != null) {
            this.joinNotify.clearAll();
        }

        if (this.nick != null) {
            this.nick.clearAll();
        }


        instance = null;
        return CoreShutdownResult.success(name());
    }

    public VisibilityService visibility() {
        return this.visibility;
    }

    private void registerVisibilityPlaceholders() {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return;
        }

        this.visibilityPlaceholders = new VisibilityPlaceholderExpansion(this.visibility);

        if (!this.visibilityPlaceholders.register()) {
            this.visibilityPlaceholders = null;
        }
    }

    private void registerCommands() {
        register(
            new FlyCommand(this::settings, this.messages, this.targets),
            settings().commands().fly()
        );
        register(new GodCommand(
            this::settings,
            this.messages,
            this.targets,
            this.godMode
        ), settings().commands().god());
        register(
            new HealCommand(this::settings, this.messages, this.targets),
            settings().commands().heal()
        );
        register(
            new FeedCommand(this::settings, this.messages, this.targets),
            settings().commands().feed()
        );
        register(new GameModeCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().gamemode());
        register(
            new GmcCommand(this::settings, this.messages, this.targets),
            settings().commands().gmc()
        );
        register(
            new GmsCommand(this::settings, this.messages, this.targets),
            settings().commands().gms()
        );
        register(
            new GmaCommand(this::settings, this.messages, this.targets),
            settings().commands().gma()
        );
        register(new GmspCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().gmsp());
        register(
            new SpeedCommand(this::settings, this.messages, this.targets),
            settings().commands().speed()
        );
        register(
            new FlySpeedCommand(this::settings, this.messages, this.targets),
            settings().commands().flySpeed()
        );
        register(
            new WalkSpeedCommand(this::settings, this.messages, this.targets),
            settings().commands().walkSpeed()
        );
        register(new WorkbenchCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().workbench());
        register(new EnderChestCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().enderchest());
        register(
            new HatCommand(this::settings, this.messages, this.targets),
            settings().commands().hat()
        );
        register(new ClearInventoryCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().clearInventory());
        register(new RepairCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().repair());
        register(new TeleportCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().teleport());
        register(new TeleportHereCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().teleportHere());
        register(
            new TopCommand(this::settings, this.messages, this.targets),
            settings().commands().top()
        );
        register(
            new DayCommand(this::settings, this.messages, this.targets),
            settings().commands().day()
        );
        register(
            new NightCommand(this::settings, this.messages, this.targets),
            settings().commands().night()
        );
        register(
            new TimeCommand(this::settings, this.messages, this.targets),
            settings().commands().time()
        );
        register(new WeatherCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().weather());
        register(new BackCommand(
            this::settings,
            this.messages,
            this.targets,
            this.back
        ), settings().commands().back());
        register(
            new NearCommand(this::settings, this.messages, this.targets),
            settings().commands().near()
        );
        register(
            new WhoisCommand(this::settings, this.messages, this.targets),
            settings().commands().whois()
        );
        register(
            new ListCommand(this::settings, this.messages, this.targets),
            settings().commands().list()
        );
        register(new AfkCommand(
            this::settings,
            this.messages,
            this.targets,
            this.afk
        ), settings().commands().afk());
        register(
            new SuicideCommand(this::settings, this.messages, this.targets),
            settings().commands().suicide()
        );
        register(
            new PersonalTimeCommand(this::settings, this.messages, this.targets),
            settings().commands().personalTime()
        );
        register(new PersonalWeatherCommand(
            this::settings,
            this.messages,
            this.targets
        ), settings().commands().personalWeather());
        register(
            new RealNameCommand(this::settings, this.messages, this.targets),
            settings().commands().realName()
        );
        register(new NickCommand(
            this::settings,
            this.messages,
            this.targets,
            this.nick
        ), settings().commands().nick());
        register(new NickOffCommand(
            this::settings,
            this.messages,
            this.targets,
            this.nick
        ), settings().commands().nickOff());
        register(
            new InvSeeCommand(this::settings, this.messages, this.targets, this.invSeeMenus),
            settings().commands().invsee()
        );
        register(new VanishCommand(
            this::settings,
            this.messages,
            this.targets,
            this.visibility,
            this.visibilityMenus
        ), settings().commands().vanish());
        register(new DisguiseCommand(
            this::settings,
            this.messages,
            this.targets,
            this.visibility,
            this.visibilityMenus
        ), settings().commands().disguise());
        register(
            new ExtinguishCommand(this::settings, this.messages, this.targets),
            settings().commands().extinguish()
        );
        register(
            new BurnCommand(this::settings, this.messages, this.targets),
            settings().commands().burn()
        );
        register(
            new GiveCommand(this::settings, this.messages, this.targets),
            settings().commands().give()
        );
        register(
            new ItemCommand(this::settings, this.messages, this.targets),
            settings().commands().item()
        );
        register(
            new MoreCommand(this::settings, this.messages, this.targets),
            settings().commands().more()
        );
        register(
            new EnchantCommand(this::settings, this.messages, this.targets),
            settings().commands().enchant()
        );
        register(
            new ExpCommand(this::settings, this.messages, this.targets),
            settings().commands().exp()
        );
        register(new JoinNotifyCommand(
            this::settings,
            this.messages,
            this.targets,
            this.joinNotify
        ), settings().commands().joinNotify());
    }

    private void register(AbstractCommand command, UtilityCommandState state) {
        if (!state.enabled()) {
            return;
        }

        context().commands().register(command, state.aliases(), state.permission());
    }

    private UtilitySettings settings() {
        return context().configuration().utilitySettings();
    }
}
