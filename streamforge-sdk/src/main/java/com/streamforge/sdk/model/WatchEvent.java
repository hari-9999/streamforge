package com.streamforge.sdk.model;

import java.time.Instant;
import java.util.UUID;

public record WatchEvent(UUID eventId, UUID userId, UUID titleId, String type,
                         long positionSeconds, Instant occurredAt) {}
