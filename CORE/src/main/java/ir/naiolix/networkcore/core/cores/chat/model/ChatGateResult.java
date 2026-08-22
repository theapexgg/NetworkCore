package ir.naiolix.networkcore.core.cores.chat.model;

public record ChatGateResult(boolean allowed, String message, ChatSendResult result) {

    public static ChatGateResult allow(String message) {
        return new ChatGateResult(true, message, ChatSendResult.SENT);
    }

    public static ChatGateResult deny(ChatSendResult result) {
        return new ChatGateResult(false, "", result);
    }
}
