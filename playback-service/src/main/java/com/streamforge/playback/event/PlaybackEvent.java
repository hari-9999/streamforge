package com.streamforge.playback.event;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public record PlaybackEvent(
        @NotNull UUID eventId,
        @NotNull UUID userId,
        @NotNull UUID titleId,
        @NotNull EventType type,
        @PositiveOrZero long positionSeconds,
        @NotNull Instant occurredAt) {

    public enum EventType { PLAY, PAUSE, SEEK, STOP, COMPLETE }
}
