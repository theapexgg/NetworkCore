package ir.naiolix.networkcore.core.cores.punishment.menus;

public final class PunishmentMenuLayout {

    public static final int PUNISH_SIZE = 54;
    public static final int CONFIRM_SIZE = 27;
    public static final int HISTORY_SIZE = 45;
    public static final int SIZE = HISTORY_SIZE;

    public static final int INFO_SLOT = 4;

    public static final int BAN_SELECT_SLOT = 20;
    public static final int MUTE_SELECT_SLOT = 21;
    public static final int BLACKLIST_SELECT_SLOT = 22;
    public static final int KICK_SELECT_SLOT = 23;
    public static final int WARN_SELECT_SLOT = 24;
    public static final int HISTORY_SELECT_SLOT = 30;
    public static final int UNBAN_SLOT = 32;
    public static final int UNMUTE_SLOT = 33;
    public static final int UNBLACKLIST_SLOT = 34;
    public static final int CLOSE_SLOT = 49;

    public static final int[] LADDER_CONTENT_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 22, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34,
        37, 38, 39, 40, 41, 42, 43
    };
    public static final int LADDER_BACK_SLOT = 49;

    public static final int CONFIRM_INFO_SLOT = 4;
    public static final int CONFIRM_APPLY_SLOT = 13;
    public static final int CONFIRM_REVOKE_SLOT = 11;
    public static final int CONFIRM_FALSE_REVOKE_SLOT = 15;
    public static final int CONFIRM_CANCEL_SLOT = 22;

    public static final int[] PUNISH_CONTENT_SLOTS = LADDER_CONTENT_SLOTS;
    public static final int[] HISTORY_CONTENT_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 22, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34
    };
    public static final int[] CONTENT_SLOTS = HISTORY_CONTENT_SLOTS;
    public static final int[] CATEGORY_SLOTS = {20, 21, 22, 23, 24};
    public static final int[] STATUS_SLOTS = {21, 22, 23};
    public static final int PREVIOUS_SLOT = 36;
    public static final int BACK_SLOT = 40;
    public static final int NEXT_SLOT = 44;
    public static final int PUNISH_PREVIOUS_SLOT = 45;
    public static final int PUNISH_BACK_SLOT = 49;
    public static final int PUNISH_NEXT_SLOT = 53;

    private PunishmentMenuLayout() {
    }
}
