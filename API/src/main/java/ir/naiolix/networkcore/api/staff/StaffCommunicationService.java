package ir.naiolix.networkcore.api.staff;

import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface StaffCommunicationService {

    CompletionStage<StaffMessageResult> publish(
        StaffChannel channel,
        UUID senderId,
        String senderName,
        String message
    );
}
