package com.streamforge.graphql.client;

import com.streamforge.graphql.model.TitleDto;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class RestCatalogApi implements CatalogApi {
    private final RestClient client;

    public RestCatalogApi(RestClient.Builder builder, @Value("${streamforge.catalog.url}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    @Override
    public List<TitleDto> listTitles() {
        List<TitleDto> titles = client.get().uri("/api/v1/titles").retrieve()
                .body(new ParameterizedTypeReference<List<TitleDto>>() {});
        return titles == null ? List.of() : titles;
    }

    @Override
    public Optional<TitleDto> findTitle(String id) {
        try {
            return Optional.ofNullable(client.get().uri("/api/v1/titles/{id}", id).retrieve().body(TitleDto.class));
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND || e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                return Optional.empty();
            }
            throw e;
        }
    }
}
