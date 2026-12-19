package com.streamforge.graphql.client;

import com.streamforge.graphql.model.WatchEventDto;
import java.util.List;

/** What the GraphQL layer needs from the playback service. */
public interface PlaybackApi {
    List<WatchEventDto> watchHistory(String userId);
}
