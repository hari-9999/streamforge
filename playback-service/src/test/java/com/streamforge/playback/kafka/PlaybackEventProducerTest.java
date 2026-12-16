package com.streamforge.playback.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamforge.playback.event.PlaybackEvent;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class PlaybackEventProducerTest {

    /** Hand-written stub: records what was sent instead of talking to Kafka. */
    static class CapturingTemplate extends KafkaTemplate<String, String> {
        String topic;
        String key;
        String value;

        CapturingTemplate() {
            super(new DefaultKafkaProducerFactory<>(Map.of()));
        }

        @Override
        public CompletableFuture<SendResult<String, String>> send(String topic, String key, String data) {
            this.topic = topic;
            this.key = key;
            this.value = data;
            return CompletableFuture.completedFuture(null);
        }
    }

    @Test
    void publishesJsonKeyedByUserId() throws Exception {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        CapturingTemplate template = new CapturingTemplate();
        PlaybackEventProducer producer = new PlaybackEventProducer(template, mapper);
        UUID userId = UUID.randomUUID();
        PlaybackEvent event = new PlaybackEvent(UUID.randomUUID(), userId, UUID.randomUUID(),
                PlaybackEvent.EventType.PLAY, 0, Instant.parse("2026-12-14T10:00:00Z"));

        producer.publish(event);

        assertThat(template.topic).isEqualTo(KafkaTopicConfig.PLAYBACK_TOPIC);
        assertThat(template.key).isEqualTo(userId.toString());
        assertThat(mapper.readValue(template.value, PlaybackEvent.class)).isEqualTo(event);
    }
}