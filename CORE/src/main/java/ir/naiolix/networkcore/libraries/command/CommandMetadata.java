package ir.naiolix.networkcore.libraries.command;

import java.util.List;
import java.util.Set;

public record CommandMetadata(
    String name,
    List<String> aliases,
    String permission,
    String description,
    Set<SenderType> senderTypes
) {
}
