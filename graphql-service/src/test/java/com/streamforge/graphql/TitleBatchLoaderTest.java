package com.streamforge.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import com.streamforge.graphql.client.CatalogApi;
import com.streamforge.graphql.fetcher.TitleBatchLoader;
import com.streamforge.graphql.model.TitleDto;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TitleBatchLoaderTest {

    /** Hand-written stub that counts how often the catalog is called. */
    static class CountingCatalog implements CatalogApi {
        int listCalls;

        @Override
        public List<TitleDto> listTitles() {
            listCalls++;
            return List.of(
                    new TitleDto("t1", "Dark Matter", "Sci-fi", "Sci-Fi", 2024),
                    new TitleDto("t2", "Stranger Code", "Thriller", "Thriller", 2023),
                    new TitleDto("t3", "Kernel Panic", "Drama", "Drama", 2022));
        }

        @Override
        public Optional<TitleDto> findTitle(String id) {
            return Optional.empty();
        }
    }

    @Test
    void returnsOnlyRequestedTitlesWithASingleCatalogCall() {
        CountingCatalog catalog = new CountingCatalog();
        TitleBatchLoader loader = new TitleBatchLoader(catalog);

        Map<String, TitleDto> result = loader.load(Set.of("t1", "t3", "missing")).toCompletableFuture().join();

        assertThat(result).containsOnlyKeys("t1", "t3");
        assertThat(result.get("t1").name()).isEqualTo("Dark Matter");
        assertThat(catalog.listCalls).isEqualTo(1);
    }

    @Test
    void unknownIdsAreSimplyAbsent() {
        TitleBatchLoader loader = new TitleBatchLoader(new CountingCatalog());

        Map<String, TitleDto> result = loader.load(Set.of("nope")).toCompletableFuture().join();

        assertThat(result).isEmpty();
    }
}
