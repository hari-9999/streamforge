package com.streamforge.graphql.fetcher;

import com.netflix.graphql.dgs.DgsDataLoader;
import com.streamforge.graphql.client.CatalogApi;
import com.streamforge.graphql.model.TitleDto;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.dataloader.MappedBatchLoader;

/**
 * Solves the N+1 problem: however many watch events ask for their title in one query,
 * the catalog is called once. (The catalog has no "by ids" endpoint yet, so one list call is the batch.)
 */
@DgsDataLoader(name = "titles")
public class TitleBatchLoader implements MappedBatchLoader<String, TitleDto> {
    private final CatalogApi catalog;

    public TitleBatchLoader(CatalogApi catalog) {
        this.catalog = catalog;
    }

    @Override
    public CompletionStage<Map<String, TitleDto>> load(Set<String> ids) {
        return CompletableFuture.supplyAsync(() -> loadNow(ids));
    }

    Map<String, TitleDto> loadNow(Set<String> ids) {
        Map<String, TitleDto> found = new HashMap<>();
        for (TitleDto title : catalog.listTitles()) {
            if (ids.contains(title.id())) {
                found.put(title.id(), title);
            }
        }
        return found;
    }
}
