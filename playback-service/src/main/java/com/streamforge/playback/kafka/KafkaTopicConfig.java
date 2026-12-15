package com.streamforge.playback.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {
    public static final String PLAYBACK_TOPIC = "playback-events";

    @Bean
    NewTopic playbackTopic() {
        return TopicBuilder.name(PLAYBACK_TOPIC).partitions(3).replicas(1).build();
    }
}
