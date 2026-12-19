package com.streamforge.assistant.embedding;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Local embedder with no model and no API key: signed feature hashing of words and character trigrams,
 * normalised to unit length. It captures lexical overlap (shared words and word stems), not deep meaning.
 * Swap in a neural embedding model behind {@link EmbeddingClient} for true semantic search.
 */
@Component
public class HashingEmbeddingClient implements EmbeddingClient {
    static final int DIMENSIONS = 512;
    private static final float WORD_WEIGHT = 1.0f;
    private static final float TRIGRAM_WEIGHT = 0.35f;

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "and", "or", "of", "to", "in", "on", "for", "with", "about", "is", "are", "was",
            "were", "be", "it", "its", "this", "that", "what", "which", "who", "me", "show", "give", "find",
            "some", "any", "you", "my", "do", "does", "can", "please", "like", "movie", "movies", "series",
            "title", "titles", "watch", "recommend");

    @Override
    public float[] embed(String text) {
        float[] vector = new float[DIMENSIONS];
        for (String token : tokens(text)) {
            add(vector, "w:" + token, WORD_WEIGHT);
            String padded = "#" + token + "#";
            for (int i = 0; i + 3 <= padded.length(); i++) {
                add(vector, "g:" + padded.substring(i, i + 3), TRIGRAM_WEIGHT);
            }
        }
        normalise(vector);
        return vector;
    }

    static List<String> tokens(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null) {
            return tokens;
        }
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{Nd}]+")) {
            if (raw.length() < 2 || STOP_WORDS.contains(raw)) {
                continue;
            }
            tokens.add(stem(raw));
        }
        return tokens;
    }

    /** Crude plural handling, so "thrillers" matches "thriller". */
    private static String stem(String token) {
        if (token.length() > 3 && token.endsWith("s") && !token.endsWith("ss")) {
            return token.substring(0, token.length() - 1);
        }
        return token;
    }

    private static void add(float[] vector, String feature, float weight) {
        int hash = fnv1a(feature);
        int index = (hash & 0x7fffffff) % DIMENSIONS;
        float sign = (hash >>> 31) == 0 ? 1f : -1f;
        vector[index] += sign * weight;
    }

    private static int fnv1a(String value) {
        int hash = 0x811c9dc5;
        for (byte b : value.getBytes(StandardCharsets.UTF_8)) {
            hash ^= (b & 0xff);
            hash *= 0x01000193;
        }
        return hash;
    }

    private static void normalise(float[] vector) {
        double sum = 0;
        for (float v : vector) {
            sum += (double) v * v;
        }
        if (sum == 0) {
            return;
        }
        float norm = (float) Math.sqrt(sum);
        for (int i = 0; i < vector.length; i++) {
            vector[i] /= norm;
        }
    }
}
