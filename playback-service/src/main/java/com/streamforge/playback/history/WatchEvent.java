package com.streamforge.playback.history;

import com.streamforge.playback.event.PlaybackEvent.EventType;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "watch_events", uniqueConstraints = @UniqueConstraint(columnNames = "eventId"))
public class WatchEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false)
    private UUID eventId;
    @Column(nullable = false)
    private UUID userId;
    @Column(nullable = false)
    private UUID titleId;
    @Enumerated(EnumType.STRING)
    private EventType type;
    private long positionSeconds;
    private Instant occurredAt;

    protected WatchEvent() {}

    public WatchEvent(UUID eventId, UUID userId, UUID titleId, EventType type,
                      long positionSeconds, Instant occurredAt) {
        this.eventId = eventId;
        this.userId = userId;
        this.titleId = titleId;
        this.type = type;
        this.positionSeconds = positionSeconds;
        this.occurredAt = occurredAt;
    }

    public UUID getEventId() { return eventId; }
    public UUID getUserId() { return userId; }
    public UUID getTitleId() { return titleId; }
    public EventType getType() { return type; }
    public long getPositionSeconds() { return positionSeconds; }
    public Instant getOccurredAt() { return occurredAt; }
}
