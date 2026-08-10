package ir.naiolix.networkcore.api.friends;

public record FriendCounts(
    int total,
    int online,
    int pending
) {
}
