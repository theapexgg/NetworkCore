package ir.naiolix.networkcore.core.dependency;

public record CoreDependency(String name, boolean required) {

    public CoreDependency {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("dependency name cannot be blank");
        }
    }
}
