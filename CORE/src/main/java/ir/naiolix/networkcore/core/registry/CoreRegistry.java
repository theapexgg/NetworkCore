package ir.naiolix.networkcore.core.registry;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class CoreRegistry {

    private final Map<String, CoreRegistration> registrations;

    public CoreRegistry() {
        this.registrations = new LinkedHashMap<>();
    }

    public void register(CoreRegistration registration) {
        String name = registration.core().name().toLowerCase();

        if (this.registrations.putIfAbsent(name, registration) != null) {
            throw new IllegalStateException("Core is already registered: " + name);
        }
    }

    public Optional<CoreRegistration> find(String name) {
        return Optional.ofNullable(this.registrations.get(name.toLowerCase()));
    }

    public Collection<CoreRegistration> registrations() {
        return List.copyOf(this.registrations.values());
    }

    public void clear() {
        this.registrations.clear();
    }
}
