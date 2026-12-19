package com.streamforge.graphql.client;

import com.streamforge.graphql.model.TitleDto;
import java.util.List;
import java.util.Optional;

/** What the GraphQL layer needs from the catalog service. */
public interface CatalogApi {
    List<TitleDto> listTitles();

    Optional<TitleDto> findTitle(String id);
}
