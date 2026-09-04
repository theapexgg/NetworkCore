package ir.naiolix.networkcore.core.cores.friends.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Updates;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.core.cores.friends.model.FriendOperationResult;
import ir.naiolix.networkcore.core.cores.friends.model.FriendRecord;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class FriendRepository extends MongoRepository {

    private static final String COLLECTION = "friends";
    private static final String PENDING = "PENDING";
    private static final String ACCEPTED = "ACCEPTED";

    public FriendRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("members"), new IndexOptions());
            collection().createIndex(Indexes.ascending("status"), new IndexOptions());
            collection().createIndex(Indexes.ascending("requesterId"), new IndexOptions());
            collection().createIndex(Indexes.ascending("recipientId"), new IndexOptions());
        });
    }

    public CompletableFuture<FriendOperationResult> request(
        UUID requesterId,
        String requesterName,
        UUID recipientId,
        String recipientName
    ) {
        return supplyAsync(() -> {
            if (requesterId.equals(recipientId)) {
                return FriendOperationResult.SELF;
            }

            String key = key(requesterId, recipientId);
            Document existing = collection().find(Filters.eq("_id", key)).first();
            Instant now = Instant.now();

            if (existing != null) {
                String status = existing.getString("status");
                String requester = existing.getString("requesterId");

                if (ACCEPTED.equals(status)) {
                    return FriendOperationResult.ALREADY_FRIENDS;
                }

                if (requesterId.toString().equals(requester)) {
                    return FriendOperationResult.ALREADY_REQUESTED;
                }

                collection().updateOne(
                    Filters.eq("_id", key),
                    Updates.combine(
                        Updates.set("status", ACCEPTED),
                        Updates.set("updatedAt", now.toString())
                    )
                );
                return FriendOperationResult.ACCEPTED;
            }

            collection().replaceOne(
                Filters.eq("_id", key),
                new Document("_id", key)
                    .append("members", List.of(requesterId.toString(), recipientId.toString()))
                    .append("firstId", first(requesterId, recipientId).toString())
                    .append("firstName", first(requesterId, recipientId).equals(requesterId)
                        ? requesterName : recipientName)
                    .append("secondId", second(requesterId, recipientId).toString())
                    .append("secondName", second(requesterId, recipientId).equals(requesterId)
                        ? requesterName : recipientName)
                    .append("requesterId", requesterId.toString())
                    .append("requesterName", requesterName)
                    .append("recipientId", recipientId.toString())
                    .append("recipientName", recipientName)
                    .append("status", PENDING)
                    .append("createdAt", now.toString())
                    .append("updatedAt", now.toString()),
                new ReplaceOptions().upsert(true)
            );
            return FriendOperationResult.SENT;
        });
    }

    public CompletableFuture<FriendOperationResult> accept(UUID viewerId, UUID targetId) {
        return supplyAsync(() -> {
            Document existing = collection()
                .find(Filters.eq("_id", key(viewerId, targetId)))
                .first();

            if (existing == null || !PENDING.equals(existing.getString("status"))) {
                return FriendOperationResult.NO_REQUEST;
            }

            if (!viewerId.toString().equals(existing.getString("recipientId"))) {
                return FriendOperationResult.NO_REQUEST;
            }

            collection().updateOne(
                Filters.eq("_id", key(viewerId, targetId)),
                Updates.combine(
                    Updates.set("status", ACCEPTED),
                    Updates.set("updatedAt", Instant.now().toString())
                )
            );
            return FriendOperationResult.ACCEPTED;
        });
    }

    public CompletableFuture<FriendOperationResult> deny(UUID viewerId, UUID targetId) {
        return supplyAsync(() -> {
            Document existing = collection()
                .find(Filters.eq("_id", key(viewerId, targetId)))
                .first();

            if (existing == null || !PENDING.equals(existing.getString("status"))) {
                return FriendOperationResult.NO_REQUEST;
            }

            if (!viewerId.toString().equals(existing.getString("recipientId"))) {
                return FriendOperationResult.NO_REQUEST;
            }

            collection().deleteOne(Filters.eq("_id", key(viewerId, targetId)));
            return FriendOperationResult.DENIED;
        });
    }

    public CompletableFuture<FriendOperationResult> remove(UUID viewerId, UUID targetId) {
        return supplyAsync(() -> collection()
            .deleteOne(Filters.eq("_id", key(viewerId, targetId)))
            .getDeletedCount() > 0L
            ? FriendOperationResult.REMOVED
            : FriendOperationResult.NOT_FRIENDS);
    }

    public CompletableFuture<List<FriendRecord>> friends(UUID viewerId) {
        return supplyAsync(() -> collection()
            .find(Filters.and(
                Filters.eq("status", ACCEPTED),
                Filters.eq("members", viewerId.toString())
            ))
            .map(this::toRecord)
            .into(new ArrayList<>()));
    }

    public CompletableFuture<List<FriendRecord>> pending(UUID viewerId) {
        return supplyAsync(() -> collection()
            .find(Filters.and(
                Filters.eq("status", PENDING),
                Filters.eq("recipientId", viewerId.toString())
            ))
            .map(this::toRecord)
            .into(new ArrayList<>()));
    }

    public CompletableFuture<Long> countFriends(UUID viewerId) {
        return supplyAsync(() -> collection().countDocuments(Filters.and(
            Filters.eq("status", ACCEPTED),
            Filters.eq("members", viewerId.toString())
        )));
    }

    public CompletableFuture<Long> countPending(UUID viewerId) {
        return supplyAsync(() -> collection().countDocuments(Filters.and(
            Filters.eq("status", PENDING),
            Filters.eq("recipientId", viewerId.toString())
        )));
    }

    public CompletableFuture<List<UUID>> friendMemberIds(UUID viewerId) {
        return supplyAsync(() -> {
            List<UUID> ids = new ArrayList<>();
            String viewer = viewerId.toString();
            for (Document document : collection()
                .find(Filters.and(
                    Filters.eq("status", ACCEPTED),
                    Filters.eq("members", viewer)
                ))
                .projection(new Document("members", 1))) {
                Object raw = document.get("members");
                if (!(raw instanceof List<?> members)) {
                    continue;
                }
                for (Object member : members) {
                    if (member == null) {
                        continue;
                    }
                    String value = member.toString();
                    if (viewer.equals(value)) {
                        continue;
                    }
                    try {
                        ids.add(UUID.fromString(value));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
            return ids;
        });
    }

    private FriendRecord toRecord(Document document) {
        return new FriendRecord(
            UUID.fromString(document.getString("firstId")),
            document.getString("firstName"),
            UUID.fromString(document.getString("secondId")),
            document.getString("secondName"),
            document.getString("status"),
            Instant.parse(document.getString("createdAt")),
            Instant.parse(document.getString("updatedAt"))
        );
    }

    private String key(UUID first, UUID second) {
        UUID a = first(first, second);
        UUID b = second(first, second);
        return a + ":" + b;
    }

    private UUID first(UUID first, UUID second) {
        return first.toString().compareTo(second.toString()) <= 0 ? first : second;
    }

    private UUID second(UUID first, UUID second) {
        return first.toString().compareTo(second.toString()) <= 0 ? second : first;
    }
}
