package com.streamforge.playback.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {
    public static final String PLAYBACK_TOPIC = "playback-events";
    public static final String PLAYBACK_DLT = PLAYBACK_TOPIC + ".DLT";

    @Bean
    NewTopic playbackTopic() {
        return TopicBuilder.name(PLAYBACK_TOPIC).partitions(3).replicas(1).build();
    }

    /** Dead-letter topic: same partition count, because failed records keep their partition number. */
    @Bean
    NewTopic playbackDeadLetterTopic() {
        return TopicBuilder.name(PLAYBACK_DLT).partitions(3).replicas(1).build();
    }
}
