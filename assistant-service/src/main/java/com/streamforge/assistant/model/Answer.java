package com.streamforge.assistant.model;

import java.util.List;

/**
 * @param mode who wrote the answer: "extractive", the LLM provider name, or "extractive-fallback"
 *             when the LLM call failed and the local answer was used instead
 */
public record Answer(String answer, List<Source> sources, String mode) {

    public record Source(String titleId, String name, String genre, int releaseYear, double score) {}
}
