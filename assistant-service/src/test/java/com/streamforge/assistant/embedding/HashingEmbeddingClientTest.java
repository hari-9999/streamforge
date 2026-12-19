package com.streamforge.assistant.embedding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.streamforge.assistant.model.TitleDocument;
import com.streamforge.assistant.store.InMemoryVectorStore;
import org.junit.jupiter.api.Test;

class HashingEmbeddingClientTest {

    private final HashingEmbeddingClient embedder = new HashingEmbeddingClient();

    private static double dot(float[] a, float[] b) {
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            sum += (double) a[i] * b[i];
        }
        return sum;
    }

    @Test
    void vectorsAreUnitLength() {
        float[] vector = embedder.embed("A sci-fi thriller about physicists in deep space");

        assertThat(dot(vector, vector)).isCloseTo(1.0, within(1e-5));
    }

    @Test
    void sameWordsInDifferentCaseGiveTheSameVector() {
        assertThat(dot(embedder.embed("Dark Matter"), embedder.embed("dark matter"))).isCloseTo(1.0, within(1e-5));
    }

    @Test
    void blankTextGivesAZeroVector() {
        float[] vector = embedder.embed("   ");

        assertThat(dot(vector, vector)).isZero();
    }

    @Test
    void relevantTitleRanksFirst() {
        InMemoryVectorStore store = new InMemoryVectorStore();
        TitleDocument[] documents = {
                new TitleDocument("1", "Dark Matter", "Sci-Fi", 2024,
                        "A sci-fi thriller about physicists chasing a mysterious signal from deep space."),
                new TitleDocument("2", "Kitchen Rivals", "Reality", 2023,
                        "A cooking competition where talented chefs battle for a restaurant of their own."),
                new TitleDocument("3", "Midnight Court", "Drama", 2022,
                        "A courtroom drama about a young lawyer defending an unlikely client.")
        };
        for (TitleDocument document : documents) {
            store.put(document.titleId(), document, embedder.embed(document.embeddingText()));
        }

        assertThat(topName(store, "a thriller set in deep space")).isEqualTo("Dark Matter");
        assertThat(topName(store, "cooking show with chefs")).isEqualTo("Kitchen Rivals");
        assertThat(topName(store, "lawyer in a courtroom")).isEqualTo("Midnight Court");
    }

    private String topName(InMemoryVectorStore store, String query) {
        return store.search(embedder.embed(query), 3).get(0).document().name();
    }
}
