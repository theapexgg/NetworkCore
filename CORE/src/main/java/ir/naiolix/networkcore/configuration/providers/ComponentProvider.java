package ir.naiolix.networkcore.configuration.providers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.regex.Pattern;

public final class ComponentProvider {

    private static final Pattern GRADIENT_PATTERN = Pattern.compile(
        "(?i)<gradient:[^>]+>"
    );
    private static final Pattern OPEN_HEX_PATTERN = Pattern.compile(
        "(?i)<#[0-9a-f]{6}>"
    );
    private static final Pattern CLOSE_HEX_PATTERN = Pattern.compile(
        "(?i)</#[0-9a-f]{6}>"
    );

    private final MiniMessage miniMessage;

    public ComponentProvider() {
        this.miniMessage = MiniMessage.miniMessage();
    }

    public Component provide(String value) {
        if (value == null || value.isBlank()) {
            return Component.empty();
        }

        return this.miniMessage.deserialize(normalMinecraftColors(value));
    }

    public void increasePerformance() {
        this.miniMessage.deserialize("<gray>warmup</gray>");
    }

    private String normalMinecraftColors(String value) {
        String converted = GRADIENT_PATTERN.matcher(value).replaceAll("<gold>");
        converted = converted.replace("</gradient>", "</gold>");
        converted = converted.replace("</Gradient>", "</gold>");
        converted = OPEN_HEX_PATTERN.matcher(converted).replaceAll("<yellow>");
        return CLOSE_HEX_PATTERN.matcher(converted).replaceAll("</yellow>");
    }
}
