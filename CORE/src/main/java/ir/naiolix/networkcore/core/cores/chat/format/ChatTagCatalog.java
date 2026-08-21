package ir.naiolix.networkcore.core.cores.chat.format;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/**
 * Loads Apex tags.yml display strings for NetworkCore public chat.
 */
public final class ChatTagCatalog {

    private final JavaPlugin plugin;
    private volatile Map<String, String> displays = Map.of();

    public ChatTagCatalog(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        File file = new File(this.plugin.getDataFolder(), "tags.yml");

        if (!file.exists()) {
            this.plugin.saveResource("tags.yml", false);
        }

        Map<String, String> loaded = new LinkedHashMap<>();
        loadSection(YamlConfiguration.loadConfiguration(file), loaded);

        if (loaded.isEmpty()) {
            try (InputStream stream = this.plugin.getResource("tags.yml")) {
                if (stream != null) {
                    YamlConfiguration bundled = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(stream, StandardCharsets.UTF_8)
                    );
                    loadSection(bundled, loaded);
                }
            } catch (Exception exception) {
                this.plugin.getLogger().log(Level.WARNING, "Unable to load bundled tags.yml", exception);
            }
        }

        this.displays = Collections.unmodifiableMap(loaded);
        this.plugin.getLogger().info("Loaded " + loaded.size() + " chat tag displays.");
    }

    public Map<String, String> displays() {
        return this.displays;
    }

    private void loadSection(YamlConfiguration config, Map<String, String> target) {
        ConfigurationSection section = config.getConfigurationSection("chat-tags");

        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            if (key == null || key.isBlank()) {
                continue;
            }

            String display = section.getString(key + ".display");

            if (display == null || display.isBlank()) {
                continue;
            }

            target.put(key.toLowerCase(Locale.ROOT), display.trim());
        }
    }
}
