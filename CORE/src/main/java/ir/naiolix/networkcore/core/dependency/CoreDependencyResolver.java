package ir.naiolix.networkcore.core.dependency;

import ir.naiolix.networkcore.core.registry.CoreRegistration;
import ir.naiolix.networkcore.core.registry.CoreRegistry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CoreDependencyResolver {

    public List<CoreRegistration> resolve(CoreRegistry registry) {
        List<CoreRegistration> ordered = new ArrayList<>();
        Set<String> visiting = new HashSet<>();
        Set<String> visited = new HashSet<>();

        for (CoreRegistration registration : registry.registrations()) {
            visit(registration, registry, visiting, visited, ordered);
        }

        return List.copyOf(ordered);
    }

    private void visit(
        CoreRegistration registration,
        CoreRegistry registry,
        Set<String> visiting,
        Set<String> visited,
        List<CoreRegistration> ordered
    ) {
        String name = registration.core().name().toLowerCase();

        if (visited.contains(name)) {
            return;
        }

        if (!visiting.add(name)) {
            throw new IllegalStateException("Circular core dependency detected at " + name);
        }

        for (CoreDependency dependency : registration.dependencies()) {
            CoreRegistration target = registry.find(dependency.name()).orElse(null);

            if (target == null) {
                if (dependency.required()) {
                    throw new IllegalStateException(
                        "Missing required core dependency " + dependency.name() + " for " + name
                    );
                }

                continue;
            }

            visit(target, registry, visiting, visited, ordered);
        }

        visiting.remove(name);
        visited.add(name);
        ordered.add(registration);
    }
}
