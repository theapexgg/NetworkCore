package ir.naiolix.networkcore.configuration.settings.staff;

public record StaffSettings(
    StaffCommandSettings commands,
    StaffChannelSettings channels,
    StaffMessages messages
) {
}
