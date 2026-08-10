package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.providers.ComponentProvider;
import net.kyori.adventure.text.Component;

public final class ComponentResolver {

    private final ComponentProvider provider;

    public ComponentResolver(ComponentProvider provider) {
        this.provider = provider;
    }

    public Component resolve(String value) {
        return this.provider.provide(value);
    }

    public Component resolvePrefixed(String prefix, String message) {
        Component prefixComponent = this.provider.provide(prefix);
        Component messageComponent = this.provider.provide(message);

        return prefixComponent.append(Component.space()).append(messageComponent);
    }
}
