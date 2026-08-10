package ir.naiolix.networkcore.core.cores.punishment.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import ir.naiolix.networkcore.api.punishment.PunishmentCreateRequest;
import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentTargetType;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.core.cores.punishment.model.ActivePunishment;
import ir.naiolix.networkcore.database.DatabaseManager;
import ir.naiolix.networkcore.database.repository.MongoRepository;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class PunishmentRepository extends MongoRepository {

    private static final String COLLECTION = "punishments";

    public PunishmentRepository(DatabaseManager databaseManager, TaskExecutor executor) {
        super(databaseManager, executor, COLLECTION);
    }

    public CompletableFuture<Void> ensureIndexes() {
        return runAsync(() -> {
            collection().createIndex(Indexes.ascending("targetKey"), new IndexOptions());
            collection().createIndex(Indexes.ascending("targetId"), new IndexOptions());
            collection().createIndex(Indexes.ascending("type"), new IndexOptions());
            collection().createIndex(Indexes.ascending("active"), new IndexOptions());
            collection().createIndex(Indexes.ascending("expiresAt"), new IndexOptions());
            collection().createIndex(
                Indexes.compoundIndex(
                    Indexes.ascending("targetKey"),
                    Indexes.ascending("type"),
                    Indexes.ascending("active")
                ),
                new IndexOptions()
            );
        });
    }

    public CompletableFuture<PunishmentRecord> create(PunishmentCreateRequest request) {
        return supplyAsync(() -> {
            PunishmentRecord record = new PunishmentRecord(
                UUID.randomUUID(),
                request.type(),
                request.targetType(),
                request.targetId(),
                request.targetName(),
                request.issuerId(),
                request.issuerName(),
                request.reason(),
                request.evidence(),
                request.sourceServer(),
                Instant.now(),
                request.expiresAt(),
                activeState(request.type()),
                null,
                null,
                null,
                request.originalDurationMs() != null
                    ? request.originalDurationMs()
                    : (request.expiresAt() == null
                        ? -1L
                        : Math.max(0L, request.expiresAt().toEpochMilli() - Instant.now().toEpochMilli())),
                request.countsTowardLadder()
            );
            collection().replaceOne(
                Filters.eq("_id", record.id().toString()),
                toDocument(record, request.targetKey()),
                new ReplaceOptions().upsert(true)
            );
            return record;
        });
    }

    public CompletableFuture<Optional<PunishmentRecord>> active(
        String targetKey,
        PunishmentType type
    ) {
        return supplyAsync(() -> Optional.ofNullable(collection()
            .find(activeFilter(targetKey, type))
            .sort(Sorts.descending("createdAt"))
            .first()).map(this::toRecord));
    }

    public CompletableFuture<List<ActivePunishment>> activePunishments() {
        return supplyAsync(() -> collection()
            .find(activeFilter())
            .map(this::toActive)
            .into(new ArrayList<>()));
    }

    public CompletableFuture<Boolean> revoke(
        String targetKey,
        PunishmentType type,
        UUID issuerId,
        String issuerName,
        String reason
    ) {
        return supplyAsync(() -> collection().updateMany(
            activeFilter(targetKey, type),
            Updates.combine(
                Updates.set("active", false),
                Updates.set("revokedBy", issuerId == null ? null : issuerId.toString()),
                Updates.set("revokedByName", issuerName),
                Updates.set("revokeReason", reason),
                Updates.set("revokedAt", Instant.now().toString())
            )
        ).getModifiedCount() > 0L);
    }

    public CompletableFuture<List<PunishmentRecord>> history(UUID targetId, int limit) {
        return history(targetId, Set.of(), limit, 0);
    }

    public CompletableFuture<List<PunishmentRecord>> history(
        UUID targetId,
        Set<PunishmentType> types,
        int limit,
        int skip
    ) {
        return history(targetId, types, null, limit, skip);
    }

    public CompletableFuture<List<PunishmentRecord>> history(
        UUID targetId,
        Set<PunishmentType> types,
        Boolean active,
        int limit,
        int skip
    ) {
        return supplyAsync(() -> collection()
            .find(historyFilter("targetId", targetId.toString(), types, active))
            .sort(Sorts.descending("createdAt"))
            .skip(Math.max(0, skip))
            .limit(Math.max(1, limit))
            .map(this::toRecord)
            .into(new ArrayList<>()));
    }

    public CompletableFuture<List<PunishmentRecord>> staffHistory(
        UUID issuerId,
        Set<PunishmentType> types,
        int limit,
        int skip
    ) {
        return staffHistory(issuerId, types, null, limit, skip);
    }

    public CompletableFuture<List<PunishmentRecord>> staffHistory(
        UUID issuerId,
        Set<PunishmentType> types,
        Boolean active,
        int limit,
        int skip
    ) {
        return supplyAsync(() -> collection()
            .find(historyFilter("issuerId", issuerId.toString(), types, active))
            .sort(Sorts.descending("createdAt"))
            .skip(Math.max(0, skip))
            .limit(Math.max(1, limit))
            .map(this::toRecord)
            .into(new ArrayList<>()));
    }

    private Bson historyFilter(
        String field,
        String value,
        Set<PunishmentType> types,
        Boolean active
    ) {
        List<Bson> filters = new ArrayList<>();
        filters.add(Filters.eq(field, value));

        if (types != null && !types.isEmpty()) {
            filters.add(Filters.in("type", types.stream().map(PunishmentType::name).toList()));
        }

        if (active != null) {
            filters.add(active ? activeFilter() : previousFilter());
        }

        return Filters.and(filters);
    }

    private boolean activeState(PunishmentType type) {
        return switch (type) {
            case BAN, MUTE, BLACKLIST -> true;
            case WARN, KICK -> false;
        };
    }

    private Bson activeFilter(String targetKey, PunishmentType type) {
        return Filters.and(
            Filters.eq("targetKey", targetKey),
            Filters.eq("type", type.name()),
            activeFilter()
        );
    }

    private Bson activeFilter() {
        Instant now = Instant.now();

        return Filters.and(
            Filters.eq("active", true),
            Filters.or(
                Filters.exists("expiresAt", false),
                Filters.eq("expiresAt", null),
                Filters.gt("expiresAt", now.toString())
            )
        );
    }

    private Bson previousFilter() {
        Instant now = Instant.now();

        return Filters.or(
            Filters.eq("active", false),
            Filters.and(
                Filters.eq("active", true),
                Filters.exists("expiresAt", true),
                Filters.ne("expiresAt", null),
                Filters.lte("expiresAt", now.toString())
            )
        );
    }

    private ActivePunishment toActive(Document document) {
        PunishmentRecord record = toRecord(document);
        return ActivePunishment.from(record, document.getString("targetKey"));
    }

    private Document toDocument(PunishmentRecord record, String targetKey) {
        return new Document("_id", record.id().toString())
            .append("type", record.type().name())
            .append("targetType", record.targetType().name())
            .append("targetKey", targetKey)
            .append("targetId", record.targetId() == null ? null : record.targetId().toString())
            .append("targetName", record.targetName())
            .append("issuerId", record.issuerId() == null ? null : record.issuerId().toString())
            .append("issuerName", record.issuerName())
            .append("reason", record.reason())
            .append("evidence", record.evidence())
            .append("sourceServer", record.sourceServer())
            .append("createdAt", record.createdAt().toString())
            .append("expiresAt", record.expiresAt() == null ? null : record.expiresAt().toString())
            .append("active", record.active())
            .append("revokedBy", record.revokedBy() == null ? null : record.revokedBy().toString())
            .append("revokeReason", record.revokeReason())
            .append("revokedAt", record.revokedAt() == null ? null : record.revokedAt().toString())
            .append("originalDurationMs", record.originalDurationMs())
            .append("countsTowardLadder", record.countsTowardLadder());
    }

    private PunishmentRecord toRecord(Document document) {
        return new PunishmentRecord(
            UUID.fromString(document.getString("_id")),
            PunishmentType.valueOf(document.getString("type")),
            PunishmentTargetType.valueOf(document.getString("targetType")),
            uuid(document.getString("targetId")),
            document.getString("targetName"),
            uuid(document.getString("issuerId")),
            document.getString("issuerName"),
            document.getString("reason"),
            document.getString("evidence"),
            document.getString("sourceServer"),
            Instant.parse(document.getString("createdAt")),
            instant(document.getString("expiresAt")),
            Boolean.TRUE.equals(document.getBoolean("active")),
            uuid(document.getString("revokedBy")),
            document.getString("revokeReason"),
            instant(document.getString("revokedAt")),
            document.get("originalDurationMs") instanceof Number number
                ? number.longValue()
                : null,
            document.get("countsTowardLadder") == null
                || Boolean.TRUE.equals(document.getBoolean("countsTowardLadder"))
        );
    }

    public CompletableFuture<Optional<PunishmentRecord>> updateExpiry(
        String targetKey,
        PunishmentType type,
        Instant expiresAt
    ) {
        return supplyAsync(() -> {
            Document existing = collection()
                .find(activeFilter(targetKey, type))
                .sort(Sorts.descending("createdAt"))
                .first();
            if (existing == null) {
                return Optional.empty();
            }
            collection().updateOne(
                Filters.eq("_id", existing.getString("_id")),
                Updates.set("expiresAt", expiresAt == null ? null : expiresAt.toString())
            );
            existing.put("expiresAt", expiresAt == null ? null : expiresAt.toString());
            return Optional.of(toRecord(existing));
        });
    }

    private UUID uuid(String value) {
        return java.util.Optional.ofNullable(value)
            .filter(current -> !current.isBlank())
            .map(UUID::fromString)
            .orElse(null);
    }

    private Instant instant(String value) {
        return java.util.Optional.ofNullable(value)
            .filter(current -> !current.isBlank())
            .map(Instant::parse)
            .orElse(null);
    }
}
