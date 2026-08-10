package ir.naiolix.networkcore.configuration.settings.staff;

import java.util.List;

public record StaffCommandSettings(
    List<String> staffChatAliases,
    List<String> adminChatAliases,
    List<String> helpopAliases,
    List<String> staffListAliases,
    String staffChatPermission,
    String adminChatPermission,
    String helpopPermission,
    String staffListPermission,
    String receiveStaffPermission,
    String receiveAdminPermission,
    String receiveAlertPermission
) {
}
