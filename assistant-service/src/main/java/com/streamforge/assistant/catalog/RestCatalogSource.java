package com.streamforge.assistant.catalog;

import com.streamforge.assistant.model.TitleDto;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RestCatalogSource implements CatalogSource {
    private final RestClient client;

    public RestCatalogSource(RestClient.Builder builder, @Value("${streamforge.catalog.url}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    @Override
    public List<TitleDto> listTitles() {
        List<TitleDto> titles = client.get().uri("/api/v1/titles").retrieve()
                .body(new ParameterizedTypeReference<List<TitleDto>>() {});
        return titles == null ? List.of() : titles;
    }
}
