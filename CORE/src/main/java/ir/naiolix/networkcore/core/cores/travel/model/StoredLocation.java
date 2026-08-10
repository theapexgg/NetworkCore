package ir.naiolix.networkcore.core.cores.travel.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bson.Document;

import java.util.Optional;

public record StoredLocation(
    String server,
    String world,
    double x,
    double y,
    double z,
    float yaw,
    float pitch
) {

    public static StoredLocation from(String server, Location location) {
        World world = location.getWorld();
        String worldName = world == null ? "world" : world.getName();

        return new StoredLocation(
            server,
            worldName,
            location.getX(),
            location.getY(),
            location.getZ(),
            location.getYaw(),
            location.getPitch()
        );
    }

    public static StoredLocation fromDocument(Document document) {
        return new StoredLocation(
            document.getString("server"),
            document.getString("world"),
            number(document, "x"),
            number(document, "y"),
            number(document, "z"),
            (float) number(document, "yaw"),
            (float) number(document, "pitch")
        );
    }

    public Document toDocument() {
        return new Document("server", this.server)
            .append("world", this.world)
            .append("x", this.x)
            .append("y", this.y)
            .append("z", this.z)
            .append("yaw", this.yaw)
            .append("pitch", this.pitch);
    }

    public Optional<Location> toBukkit() {
        World bukkitWorld = Bukkit.getWorld(this.world);

        if (bukkitWorld == null) {
            return Optional.empty();
        }

        return Optional.of(new Location(
            bukkitWorld,
            this.x,
            this.y,
            this.z,
            this.yaw,
            this.pitch
        ));
    }

    private static double number(Document document, String key) {
        Number number = document.get(key, Number.class);
        return number == null ? 0.0D : number.doubleValue();
    }
}
