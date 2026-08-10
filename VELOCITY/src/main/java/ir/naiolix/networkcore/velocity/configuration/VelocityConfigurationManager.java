package ir.naiolix.networkcore.velocity.configuration;

import ir.naiolix.networkcore.velocity.configuration.files.VelocityNetworkFile;
import ir.naiolix.networkcore.velocity.configuration.files.VelocityPlayerFile;
import ir.naiolix.networkcore.velocity.configuration.files.VelocitySettingsFile;
import ir.naiolix.networkcore.velocity.configuration.resolver.VelocitySettingsResolver;
import ir.naiolix.networkcore.velocity.configuration.settings.VelocitySettings;
import net.j4c0b3y.api.config.ConfigHandler;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

public final class VelocityConfigurationManager {

    private final Path dataDirectory;
    private final VelocitySettingsFile settingsFile;
    private final VelocityNetworkFile networkFile;
    private final VelocityPlayerFile playerFile;
    private final VelocitySettingsResolver resolver;
    private volatile VelocitySettings settings;

    public VelocityConfigurationManager(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        ConfigHandler handler = new ConfigHandler(Logger.getLogger("NetworkCore-Velocity"));
        this.settingsFile = new VelocitySettingsFile(
            dataDirectory.resolve("settings.yml").toFile(),
            handler
        );
        File networkConfig = dataDirectory.resolve("cores/network.yml").toFile();
        this.networkFile = new VelocityNetworkFile(networkConfig, handler);
        File playerConfig = dataDirectory.resolve("cores/player.yml").toFile();
        this.playerFile = new VelocityPlayerFile(playerConfig, handler);
        this.resolver = new VelocitySettingsResolver();
    }

    public void load() {
        createDirectories();
        this.settingsFile.load();
        this.networkFile.load();
        this.playerFile.load();
        this.settings = this.resolver.resolve();
    }

    public void reload() {
        this.settingsFile.load();
        this.networkFile.load();
        this.playerFile.load();
        this.settings = this.resolver.resolve();
    }

    public VelocitySettings settings() {
        return this.settings;
    }

    private void createDirectories() {
        try {
            Files.createDirectories(this.dataDirectory);
            Files.createDirectories(this.dataDirectory.resolve("cores"));
        } catch (Exception exception) {
            throw new IllegalStateException(
                "Unable to create NetworkCore Velocity config folders.",
                exception
            );
        }
    }
}
