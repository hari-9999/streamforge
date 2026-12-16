package com.streamforge.playback.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final ObjectMapper objectMapper;

    public PlaybackEventConsumer(WatchEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    /**
     * Idempotent: Kafka delivers at-least-once, so duplicates are skipped by eventId.
     * Bad payloads throw InvalidEventException (no retry, straight to the DLT);
     * other failures propagate so the error handler retries and then dead-letters.
     */
    @KafkaListener(topics = KafkaTopicConfig.PLAYBACK_TOPIC, groupId = "watch-history")
    public void onEvent(String payload) {
        PlaybackEvent e = parse(payload);
        if (repository.existsByEventId(e.eventId())) {
            log.info("Duplicate event {} skipped", e.eventId());
            return;
        }
        repository.save(new WatchEvent(e.eventId(), e.userId(), e.titleId(), e.type(),
                e.positionSeconds(), e.occurredAt()));
        log.info("Stored {} for user {}", e.type(), e.userId());
    }

    private PlaybackEvent parse(String payload) {
        PlaybackEvent e;
        try {
            e = objectMapper.readValue(payload, PlaybackEvent.class);
        } catch (JsonProcessingException ex) {
            throw new InvalidEventException("Malformed playback event", ex);
        }
        if (e == null || e.eventId() == null || e.userId() == null || e.titleId() == null
                || e.type() == null || e.occurredAt() == null) {
            throw new InvalidEventException("Playback event is missing required fields");
        }
        return e;
    }
}
