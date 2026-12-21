package com.streamforge.catalog.artwork;

import java.time.Duration;

public interface ArtworkStorage {
    void store(String key, byte[] data, String contentType);

    /** A time-limited URL that lets a browser fetch the object without AWS credentials. */
    String presignedGetUrl(String key, Duration validFor);
}
