package com.streamforge.assistant.embedding;

/** Turns text into a vector. Implementations must return unit-length vectors (or all zeros for empty text). */
public interface EmbeddingClient {
    float[] embed(String text);
}
