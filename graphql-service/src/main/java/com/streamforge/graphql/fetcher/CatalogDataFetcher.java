package com.streamforge.graphql.fetcher;

import com.netflix.graphql.dgs.DgsComponent;
import com.netflix.graphql.dgs.DgsData;
import com.netflix.graphql.dgs.DgsDataFetchingEnvironment;
import com.netflix.graphql.dgs.DgsQuery;
import com.netflix.graphql.dgs.InputArgument;
import com.streamforge.graphql.client.CatalogApi;
import com.streamforge.graphql.client.PlaybackApi;
import com.streamforge.graphql.model.TitleDto;
import com.streamforge.graphql.model.WatchEventDto;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.dataloader.DataLoader;

@DgsComponent
public class CatalogDataFetcher {
    private final CatalogApi catalog;
    private final PlaybackApi playback;

    public CatalogDataFetcher(CatalogApi catalog, PlaybackApi playback) {
        this.catalog = catalog;
        this.playback = playback;
    }

    @DgsQuery
    public List<TitleDto> titles() {
        return catalog.listTitles();
    }

    @DgsQuery
    public TitleDto title(@InputArgument("id") String id) {
        return catalog.findTitle(id).orElse(null);
    }

    @DgsQuery
    public List<WatchEventDto> watchHistory(@InputArgument("userId") String userId) {
        return playback.watchHistory(userId);
    }

    /** Resolves WatchEvent.title through the batched loader instead of one catalog call per event. */
    @DgsData(parentType = "WatchEvent", field = "title")
    public CompletableFuture<TitleDto> eventTitle(DgsDataFetchingEnvironment dfe) {
        WatchEventDto event = dfe.getSource();
        DataLoader<String, TitleDto> loader = dfe.getDataLoader(TitleBatchLoader.class);
        return loader.load(event.titleId());
    }
}
