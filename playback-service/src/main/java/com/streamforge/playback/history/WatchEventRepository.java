package com.streamforge.playback.history;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchEventRepository extends JpaRepository<WatchEvent, UUID> {
    boolean existsByEventId(UUID eventId);
    List<WatchEvent> findByUserIdOrderByOccurredAtDesc(UUID userId);
}
