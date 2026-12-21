package com.streamforge.catalog.artwork;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "streamforge.artwork.enabled", havingValue = "true")
@RequestMapping("/api/v1/titles/{id}/artwork")
public class ArtworkController {
    private final ArtworkService artwork;

    public ArtworkController(ArtworkService artwork) {
        this.artwork = artwork;
    }

    /** Upload the image bytes as the request body, with Content-Type image/jpeg, image/png or image/webp. */
    @PutMapping
    public ArtworkResponse upload(@PathVariable("id") UUID id,
                                  @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) String contentType,
                                  @RequestBody byte[] body) {
        return artwork.upload(id, contentType, body);
    }

    @GetMapping
    public ArtworkResponse get(@PathVariable("id") UUID id) {
        return artwork.current(id);
    }
}
