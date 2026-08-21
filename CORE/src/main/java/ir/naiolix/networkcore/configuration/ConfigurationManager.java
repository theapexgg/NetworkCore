package ir.naiolix.networkcore.configuration;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.files.ChatFile;
import ir.naiolix.networkcore.configuration.files.GrantFile;
import ir.naiolix.networkcore.configuration.files.MessagingFile;
import ir.naiolix.networkcore.configuration.files.ModFile;
import ir.naiolix.networkcore.configuration.files.NetworkFile;
import ir.naiolix.networkcore.configuration.files.PlayerFile;
import ir.naiolix.networkcore.configuration.files.PunishmentFile;
import ir.naiolix.networkcore.configuration.files.ReportFile;
import ir.naiolix.networkcore.configuration.files.SettingsFile;
import ir.naiolix.networkcore.configuration.files.StaffFile;
import ir.naiolix.networkcore.configuration.files.TravelFile;
import ir.naiolix.networkcore.configuration.files.UtilityFile;
import ir.naiolix.networkcore.configuration.providers.ComponentProvider;
import ir.naiolix.networkcore.configuration.resolver.ComponentResolver;
import ir.naiolix.networkcore.configuration.resolver.ChatSettingsResolver;
import ir.naiolix.networkcore.core.cores.chat.format.ChatFormatDefaults;
import ir.naiolix.networkcore.core.cores.chat.format.ChatTagCatalog;
import ir.naiolix.networkcore.configuration.resolver.GrantSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.MessagingSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.ModSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.NetworkSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.PlayerSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.PunishmentSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.ReportSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.SettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.StaffSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.TravelSettingsResolver;
import ir.naiolix.networkcore.configuration.resolver.UtilitySettingsResolver;
import ir.naiolix.networkcore.configuration.settings.GlobalSettings;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.configuration.settings.NetworkSettings;
import ir.naiolix.networkcore.configuration.settings.grant.GrantSettings;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.configuration.settings.mod.ModSettings;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.configuration.settings.report.ReportSettings;
import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import net.j4c0b3y.api.config.ConfigHandler;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigurationManager {

    private final NetworkCorePlugin plugin;
    private final ConfigHandler configHandler;
    private final SettingsFile settingsFile;
    private final NetworkFile networkFile;
    private final PlayerFile playerFile;
    private final MessagingFile messagingFile;
    private final StaffFile staffFile;
    private final PunishmentFile punishmentFile;
    private final ReportFile reportFile;
    private final ChatFile chatFile;
    private final GrantFile grantFile;
    private final ModFile modFile;
    private final UtilityFile utilityFile;
    private final TravelFile travelFile;
    private final ComponentProvider componentProvider;
    private final SettingsResolver settingsResolver;
    private final NetworkSettingsResolver networkSettingsResolver;
    private final PlayerSettingsResolver playerSettingsResolver;
    private final MessagingSettingsResolver messagingSettingsResolver;
    private final StaffSettingsResolver staffSettingsResolver;
    private final PunishmentSettingsResolver punishmentSettingsResolver;
    private final ReportSettingsResolver reportSettingsResolver;
    private final ChatTagCatalog chatTagCatalog;
    private final ChatSettingsResolver chatSettingsResolver;
    private final GrantSettingsResolver grantSettingsResolver;
    private final ModSettingsResolver modSettingsResolver;
    private final UtilitySettingsResolver utilitySettingsResolver;
    private final TravelSettingsResolver travelSettingsResolver;
    private volatile GlobalSettings globalSettings;
    private volatile NetworkSettings networkSettings;
    private volatile PlayerSettings playerSettings;
    private volatile MessagingSettings messagingSettings;
    private volatile StaffSettings staffSettings;
    private volatile PunishmentSettings punishmentSettings;
    private volatile ReportSettings reportSettings;
    private volatile ChatSettings chatSettings;
    private volatile GrantSettings grantSettings;
    private volatile ModSettings modSettings;
    private volatile UtilitySettings utilitySettings;
    private volatile TravelSettings travelSettings;

    public ConfigurationManager(NetworkCorePlugin plugin) {
        this.plugin = plugin;
        this.configHandler = new ConfigHandler(plugin.getLogger());
        this.componentProvider = new ComponentProvider();
        ComponentResolver componentResolver = new ComponentResolver(this.componentProvider);
        this.settingsResolver = new SettingsResolver(componentResolver);
        this.networkSettingsResolver = new NetworkSettingsResolver(
            componentResolver,
            plugin.getDataFolder().getParentFile()
        );
        this.playerSettingsResolver = new PlayerSettingsResolver();
        this.messagingSettingsResolver = new MessagingSettingsResolver();
        this.staffSettingsResolver = new StaffSettingsResolver();
        this.punishmentSettingsResolver = new PunishmentSettingsResolver();
        this.reportSettingsResolver = new ReportSettingsResolver();
        this.chatTagCatalog = new ChatTagCatalog(plugin);
        this.chatSettingsResolver = new ChatSettingsResolver(this.chatTagCatalog::displays);
        this.grantSettingsResolver = new GrantSettingsResolver();
        this.modSettingsResolver = new ModSettingsResolver();
        this.utilitySettingsResolver = new UtilitySettingsResolver();
        this.travelSettingsResolver = new TravelSettingsResolver();

        File dataFolder = plugin.getDataFolder();
        this.settingsFile = new SettingsFile(
            new File(dataFolder, "settings.yml"),
            this.configHandler
        );
        this.networkFile = new NetworkFile(
            new File(dataFolder, "cores/network.yml"),
            this.configHandler
        );
        this.playerFile = new PlayerFile(
            new File(dataFolder, "cores/player.yml"),
            this.configHandler
        );
        this.messagingFile = new MessagingFile(
            new File(dataFolder, "cores/messaging.yml"),
            this.configHandler
        );
        this.staffFile = new StaffFile(
            new File(dataFolder, "cores/staff.yml"),
            this.configHandler
        );
        this.chatFile = new ChatFile(
            new File(dataFolder, "cores/chat.yml"),
            this.configHandler
        );
        this.punishmentFile = new PunishmentFile(
            new File(dataFolder, "cores/punishment.yml"),
            this.configHandler
        );
        this.reportFile = new ReportFile(
            new File(dataFolder, "cores/report.yml"),
            this.configHandler
        );
        this.grantFile = new GrantFile(
            new File(dataFolder, "cores/grant.yml"),
            this.configHandler
        );
        this.modFile = new ModFile(
            new File(dataFolder, "cores/mod.yml"),
            this.configHandler
        );
        this.utilityFile = new UtilityFile(
            new File(dataFolder, "cores/utilities.yml"),
            this.configHandler
        );
        this.travelFile = new TravelFile(
            new File(dataFolder, "cores/travel.yml"),
            this.configHandler
        );
    }

    public void load() {
        createDirectories();
        this.settingsFile.load();
        this.networkFile.load();
        this.playerFile.load();
        this.messagingFile.load();
        this.staffFile.load();
        this.chatFile.load();
        migrateLegacyChatFormat();
        this.chatTagCatalog.reload();
        this.punishmentFile.load();
        this.reportFile.load();
        this.grantFile.load();
        this.modFile.load();
        this.utilityFile.load();
        this.travelFile.load();
        rebuildResolvedSettings();
        this.componentProvider.increasePerformance();
    }

    public void reload() {
        this.settingsFile.load();
        this.networkFile.load();
        this.playerFile.load();
        this.messagingFile.load();
        this.staffFile.load();
        this.chatFile.load();
        migrateLegacyChatFormat();
        this.chatTagCatalog.reload();
        this.punishmentFile.load();
        this.reportFile.load();
        this.grantFile.load();
        this.modFile.load();
        this.utilityFile.load();
        this.travelFile.load();
        rebuildResolvedSettings();
    }

    public GlobalSettings globalSettings() {
        return this.globalSettings;
    }

    public NetworkSettings networkSettings() {
        return this.networkSettings;
    }

    public PlayerSettings playerSettings() {
        return this.playerSettings;
    }

    public MessagingSettings messagingSettings() {
        return this.messagingSettings;
    }

    public StaffSettings staffSettings() {
        return this.staffSettings;
    }

    public ChatSettings chatSettings() {
        return this.chatSettings;
    }

    public PunishmentSettings punishmentSettings() {
        return this.punishmentSettings;
    }

    public GrantSettings grantSettings() {
        return this.grantSettings;
    }

    public ReportSettings reportSettings() {
        return this.reportSettings;
    }

    public ModSettings modSettings() {
        return this.modSettings;
    }

    public UtilitySettings utilitySettings() {
        return this.utilitySettings;
    }

    public TravelSettings travelSettings() {
        return this.travelSettings;
    }

    private void rebuildResolvedSettings() {
        GlobalSettings resolvedGlobal = this.settingsResolver.resolve();
        NetworkSettings resolvedNetwork = this.networkSettingsResolver.resolve(resolvedGlobal);
        PlayerSettings resolvedPlayer = this.playerSettingsResolver.resolve();
        MessagingSettings resolvedMessaging = this.messagingSettingsResolver.resolve();
        StaffSettings resolvedStaff = this.staffSettingsResolver.resolve();
        PunishmentSettings resolvedPunishment = this.punishmentSettingsResolver.resolve();
        ReportSettings resolvedReport = this.reportSettingsResolver.resolve();
        ChatSettings resolvedChat = this.chatSettingsResolver.resolve();
        GrantSettings resolvedGrant = this.grantSettingsResolver.resolve();
        ModSettings resolvedMod = this.modSettingsResolver.resolve();
        UtilitySettings resolvedUtility = this.utilitySettingsResolver.resolve();
        TravelSettings resolvedTravel = this.travelSettingsResolver.resolve();
        this.globalSettings = resolvedGlobal;
        this.networkSettings = resolvedNetwork;
        this.playerSettings = resolvedPlayer;
        this.messagingSettings = resolvedMessaging;
        this.staffSettings = resolvedStaff;
        this.punishmentSettings = resolvedPunishment;
        this.reportSettings = resolvedReport;
        this.chatSettings = resolvedChat;
        this.grantSettings = resolvedGrant;
        this.modSettings = resolvedMod;
        this.utilitySettings = resolvedUtility;
        this.travelSettings = resolvedTravel;
    }


    private void migrateLegacyChatFormat() {
        String current = ChatFile.FORMAT.PUBLIC_CHAT;
        String normalized = ChatFormatDefaults.normalizePublicChat(current);

        if (normalized.equals(current == null ? "" : current.trim())) {
            return;
        }

        ChatFile.FORMAT.PUBLIC_CHAT = normalized;
        this.chatFile.save();
        this.plugin.getLogger().info(
            "Migrated cores/chat.yml public-chat to Apex format (tag/level/rank/name)."
        );
    }

    private void createDirectories() {
        Path root = this.plugin.getDataFolder().toPath();

        try {
            Files.createDirectories(root);
            Files.createDirectories(root.resolve("cores"));
        } catch (Exception exception) {
            throw new IllegalStateException(
                "Unable to create NetworkCore config folders.",
                exception
            );
        }
    }
}
