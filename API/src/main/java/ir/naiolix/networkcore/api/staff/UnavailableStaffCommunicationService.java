package ir.naiolix.networkcore.api.staff;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public enum UnavailableStaffCommunicationService implements StaffCommunicationService {
    INSTANCE;

    @Override
    public CompletionStage<StaffMessageResult> publish(
        StaffChannel channel,
        UUID senderId,
        String senderName,
        String message
    ) {
        return CompletableFuture.completedFuture(StaffMessageResult.FAILED);
    }
}
