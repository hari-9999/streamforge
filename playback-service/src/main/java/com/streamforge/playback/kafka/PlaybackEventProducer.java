package com.streamforge.playback.kafka;

import com.streamforge.playback.event.PlaybackEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class PlaybackEventProducer {
    private final KafkaTemplate<String, PlaybackEvent> kafkaTemplate;

    public PlaybackEventProducer(KafkaTemplate<String, PlaybackEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /** Keyed by userId so one user's events stay ordered within a partition. */
    public void publish(PlaybackEvent event) {
        kafkaTemplate.send(KafkaTopicConfig.PLAYBACK_TOPIC, event.userId().toString(), event);
    }
}
