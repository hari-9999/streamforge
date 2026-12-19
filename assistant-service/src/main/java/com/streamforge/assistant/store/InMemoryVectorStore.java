package com.streamforge.assistant.store;

import com.streamforge.assistant.model.ScoredDocument;
import com.streamforge.assistant.model.TitleDocument;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Exact (brute-force) cosine search. Fine for thousands of titles; swap for pgvector beyond that. */
@Component
public class InMemoryVectorStore implements VectorStore {

    private record Entry(TitleDocument document, float[] vector) {}

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    @Override
    public void put(String id, TitleDocument document, float[] vector) {
        entries.put(id, new Entry(document, vector));
    }

    @Override
    public void remove(String id) {
        entries.remove(id);
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public List<ScoredDocument> search(float[] query, int k) {
        return entries.values().stream()
                .map(entry -> new ScoredDocument(entry.document(), dot(query, entry.vector())))
                .sorted(Comparator.comparingDouble(ScoredDocument::score).reversed())
                .limit(Math.max(k, 0))
                .toList();
    }

    private static double dot(float[] a, float[] b) {
        if (a.length != b.length) {
            return 0;
        }
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            sum += (double) a[i] * b[i];
        }
        return sum;
    }
}
