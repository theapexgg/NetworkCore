package ir.naiolix.networkcore.configuration.settings.travel;

import java.util.Objects;

public record TravelGuiSettings(
    String borderMaterial,
    String homeMaterial,
    String warpMaterial,
    String emptyMaterial,
    String previousMaterial,
    String nextMaterial
) {

    public TravelGuiSettings {
        Objects.requireNonNull(borderMaterial, "borderMaterial");
        Objects.requireNonNull(homeMaterial, "homeMaterial");
        Objects.requireNonNull(warpMaterial, "warpMaterial");
        Objects.requireNonNull(emptyMaterial, "emptyMaterial");
        Objects.requireNonNull(previousMaterial, "previousMaterial");
        Objects.requireNonNull(nextMaterial, "nextMaterial");
    }
}
