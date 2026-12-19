package com.streamforge.graphql.client;

import com.streamforge.graphql.model.WatchEventDto;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RestPlaybackApi implements PlaybackApi {
    private final RestClient client;

    public RestPlaybackApi(RestClient.Builder builder, @Value("${streamforge.playback.url}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    @Override
    public List<WatchEventDto> watchHistory(String userId) {
        List<WatchEventDto> events = client.get().uri("/api/v1/history/{userId}", userId).retrieve()
                .body(new ParameterizedTypeReference<List<WatchEventDto>>() {});
        return events == null ? List.of() : events;
    }
}
