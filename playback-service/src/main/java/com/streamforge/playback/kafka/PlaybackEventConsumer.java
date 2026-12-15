package com.streamforge.playback.kafka;

import com.streamforge.playback.event.PlaybackEvent;
import com.streamforge.playback.history.WatchEvent;
import com.streamforge.playback.history.WatchEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PlaybackEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(PlaybackEventConsumer.class);
    private final WatchEventRepository repository;

    public PlaybackEventConsumer(WatchEventRepository repository) {
        this.repository = repository;
    }

    /** Idempotent: Kafka delivers at-least-once, so duplicates are skipped by eventId. */
    @KafkaListener(topics = KafkaTopicConfig.PLAYBACK_TOPIC, groupId = "watch-history")
    public void onEvent(PlaybackEvent e) {
        if (repository.existsByEventId(e.eventId())) {
            log.info("Duplicate event {} skipped", e.eventId());
            return;
        }
        repository.save(new WatchEvent(e.eventId(), e.userId(), e.titleId(), e.type(),
                e.positionSeconds(), e.occurredAt()));
        log.info("Stored {} for user {}", e.type(), e.userId());
    }
}
