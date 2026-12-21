package com.streamforge.catalog.artwork;

/** An uploaded image was refused. {@link #status()} is the HTTP status to answer with. */
public class ArtworkRejectedException extends RuntimeException {
    private final int status;

    public ArtworkRejectedException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
