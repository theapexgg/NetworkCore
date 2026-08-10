package ir.naiolix.networkcore.core.registry;

import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.dependency.CoreDependency;

import java.util.Set;

public record CoreRegistration(Core core, Set<CoreDependency> dependencies) {

    public CoreRegistration {
        if (core == null || dependencies == null) {
            throw new IllegalArgumentException("core and dependencies cannot be null");
        }

        dependencies = Set.copyOf(dependencies);
    }
}
