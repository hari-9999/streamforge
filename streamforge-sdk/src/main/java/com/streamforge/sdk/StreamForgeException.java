package com.streamforge.sdk;

/** Thrown when a call fails. {@link #status()} is the HTTP status, or -1 for network errors. */
public class StreamForgeException extends RuntimeException {
    private final int status;

    public StreamForgeException(int status, String message) {
        super(message);
        this.status = status;
    }

    public StreamForgeException(int status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
