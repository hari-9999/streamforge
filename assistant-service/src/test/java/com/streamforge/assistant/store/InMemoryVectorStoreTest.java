package com.streamforge.assistant.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.streamforge.assistant.model.ScoredDocument;
import com.streamforge.assistant.model.TitleDocument;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryVectorStoreTest {

    private static TitleDocument doc(String id) {
        return new TitleDocument(id, "Title " + id, "Drama", 2024, "desc");
    }

    @Test
    void returnsBestMatchesFirstAndHonoursK() {
        InMemoryVectorStore store = new InMemoryVectorStore();
        store.put("a", doc("a"), new float[] {1f, 0f});
        store.put("b", doc("b"), new float[] {0f, 1f});
        store.put("c", doc("c"), new float[] {0.6f, 0.8f});

        List<ScoredDocument> top = store.search(new float[] {1f, 0f}, 2);

        assertThat(top).extracting(hit -> hit.document().titleId()).containsExactly("a", "c");
        assertThat(top.get(0).score()).isGreaterThan(top.get(1).score());
    }

    @Test
    void removeAndSizeWork() {
        InMemoryVectorStore store = new InMemoryVectorStore();
        store.put("a", doc("a"), new float[] {1f, 0f});
        store.put("b", doc("b"), new float[] {0f, 1f});

        store.remove("a");

        assertThat(store.size()).isEqualTo(1);
        assertThat(store.search(new float[] {1f, 0f}, 5)).hasSize(1);
    }

    @Test
    void mismatchedVectorLengthsScoreZeroInsteadOfFailing() {
        InMemoryVectorStore store = new InMemoryVectorStore();
        store.put("a", doc("a"), new float[] {1f, 0f, 0f});

        assertThat(store.search(new float[] {1f, 0f}, 1).get(0).score()).isZero();
    }
}
