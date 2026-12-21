package com.streamforge.catalog.artwork;

import com.streamforge.catalog.Title;
import com.streamforge.catalog.TitleRepository;
import java.time.Duration;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "streamforge.artwork.enabled", havingValue = "true")
public class ArtworkService {
    static final Duration URL_VALIDITY = Duration.ofMinutes(15);

    private final TitleRepository titles;
    private final ArtworkStorage storage;

    public ArtworkService(TitleRepository titles, ArtworkStorage storage) {
        this.titles = titles;
        this.storage = storage;
    }

    public ArtworkResponse upload(UUID titleId, String contentType, byte[] data) {
        Title title = find(titleId);
        String extension;
        try {
            extension = ArtworkPolicy.validate(contentType, data);
        } catch (ArtworkRejectedException e) {
            throw new ResponseStatusException(HttpStatusCode.valueOf(e.status()), e.getMessage());
        }
        String key = ArtworkPolicy.keyFor(titleId, extension);
        storage.store(key, data, ArtworkPolicy.normalise(contentType));
        title.setArtworkKey(key);
        titles.save(title);
        return view(key);
    }

    public ArtworkResponse current(UUID titleId) {
        String key = find(titleId).getArtworkKey();
        if (key == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This title has no artwork yet");
        }
        return view(key);
    }

    private Title find(UUID titleId) {
        return titles.findById(titleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Title not found"));
    }

    private ArtworkResponse view(String key) {
        return new ArtworkResponse(key, storage.presignedGetUrl(key, URL_VALIDITY), URL_VALIDITY.toSeconds());
    }
}
