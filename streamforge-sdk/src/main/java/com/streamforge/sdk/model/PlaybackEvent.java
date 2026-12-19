package com.streamforge.sdk.model;

import java.time.Instant;
import java.util.UUID;

public record PlaybackEvent(UUID eventId, UUID userId, UUID titleId, EventType type,
                            long positionSeconds, Instant occurredAt) {

    public enum EventType { PLAY, PAUSE, SEEK, STOP, COMPLETE }

    /** Convenience factory: new random event id, timestamped now. */
    public static PlaybackEvent now(UUID userId, UUID titleId, EventType type, long positionSeconds) {
        return new PlaybackEvent(UUID.randomUUID(), userId, titleId, type, positionSeconds, Instant.now());
    }
}
