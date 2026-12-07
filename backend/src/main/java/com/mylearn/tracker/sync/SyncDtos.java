package com.mylearn.tracker.sync;

import java.util.List;
import java.util.Map;

/** Request and response bodies of {@code POST /api/sync} (docs/SYNC_PROTOCOL.md §2). */
public final class SyncDtos {

    public static final int PROTOCOL = 1;

    private SyncDtos() {
    }

    public record SyncRequest(
            Integer protocol,
            String deviceId,
            String deviceName,
            String epoch,
            Long since,
            String clientNow,
            List<Change> changes,
            List<String> planKeys,
            List<ForcedPlan> forcePlans,
            List<String> forceAck) {
        public SyncRequest(Integer protocol, String deviceId, String deviceName, String epoch, Long since,
                           String clientNow, List<Change> changes) {
            this(protocol, deviceId, deviceName, epoch, since, clientNow, changes, null, null, null);
        }

        public SyncRequest(Integer protocol, String deviceId, String deviceName, String epoch, Long since,
                           String clientNow, List<Change> changes, List<String> planKeys) {
            this(protocol, deviceId, deviceName, epoch, since, clientNow, changes, planKeys, null, null);
        }
    }

    /**
     * A whole plan sent with "Send this plan": the receiver makes its copy identical to it (every
     * row overwritten, rows missing from {@code changes} deleted), whatever the timestamps say.
     * {@code id()} = planKey@requestedAt; the phone acknowledges a received one by that id.
     * <p>A large copy may arrive in several requests, in order: every piece but the last has
     * {@code more = true} (its rows are written, nothing is deleted); the last carries {@code keep},
     * the {@code "entity:key"} of every row of the whole copy, and deletes the rows not in it.
     */
    public record ForcedPlan(String planKey, String planName, String requestedAt, List<Change> changes,
                             Boolean more, List<String> keep) {
        /** A copy sent in one piece. */
        public ForcedPlan(String planKey, String planName, String requestedAt, List<Change> changes) {
            this(planKey, planName, requestedAt, changes, null, null);
        }

        public String id() {
            return planKey + "@" + requestedAt;
        }
    }

    /** A desktop → phone send waiting for that phone's next sync. */
    public record PendingSend(String planKey, String planName, String deviceId, String deviceName, String requestedAt) {
    }

    /** One changed row; {@code data} is null when {@code deleted}. */
    public record Change(String entity, String key, String changedAt, boolean deleted, Map<String, Object> data) {
    }

    public record SyncResponse(
            int protocol,
            String epoch,
            boolean reset,
            long cursor,
            boolean more,
            String serverNow,
            int applied,
            List<Skipped> skipped,
            List<Conflict> conflicts,
            List<Change> changes,
            List<ForcedPlan> forcePlans) {
    }

    public record Skipped(String entity, String key, String reason) {
    }

    public record Conflict(String entity, String key, String resolution) {
    }

    public record Ping(String app, int protocol, String epoch) {
    }

    public record Device(String deviceId, String name, String lastSyncAt) {
    }

    /** What the desktop Settings page shows to pair a phone; only served to this computer. */
    public record Pairing(String token, int port, List<String> addresses, List<Device> devices) {
    }
}
