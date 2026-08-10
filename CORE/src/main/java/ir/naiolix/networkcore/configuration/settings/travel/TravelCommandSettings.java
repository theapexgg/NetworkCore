package ir.naiolix.networkcore.configuration.settings.travel;

import java.util.Objects;

public record TravelCommandSettings(
    TravelCommandState home,
    TravelCommandState homes,
    TravelCommandState setHome,
    TravelCommandState deleteHome,
    TravelCommandState warp,
    TravelCommandState warps,
    TravelCommandState setWarp,
    TravelCommandState deleteWarp,
    TravelCommandState spawn,
    TravelCommandState setSpawn
) {

    public TravelCommandSettings {
        Objects.requireNonNull(home, "home");
        Objects.requireNonNull(homes, "homes");
        Objects.requireNonNull(setHome, "setHome");
        Objects.requireNonNull(deleteHome, "deleteHome");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(warps, "warps");
        Objects.requireNonNull(setWarp, "setWarp");
        Objects.requireNonNull(deleteWarp, "deleteWarp");
        Objects.requireNonNull(spawn, "spawn");
        Objects.requireNonNull(setSpawn, "setSpawn");
    }
}
