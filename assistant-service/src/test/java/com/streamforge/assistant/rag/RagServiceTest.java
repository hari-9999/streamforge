package com.streamforge.assistant.rag;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.streamforge.assistant.catalog.CatalogSource;
import com.streamforge.assistant.embedding.EmbeddingClient;
import com.streamforge.assistant.llm.AnswerGenerator;
import com.streamforge.assistant.llm.ExtractiveAnswerGenerator;
import com.streamforge.assistant.model.Answer;
import com.streamforge.assistant.model.ScoredDocument;
import com.streamforge.assistant.model.TitleDto;
import com.streamforge.assistant.store.InMemoryVectorStore;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RagServiceTest {

    static class FakeCatalog implements CatalogSource {
        final List<TitleDto> titles = new ArrayList<>();
        boolean down;

        @Override
        public List<TitleDto> listTitles() {
            if (down) {
                throw new IllegalStateException("catalog down");
            }
            return List.copyOf(titles);
        }
    }

    /** Two-dimensional toy embedding: "space" points one way, "cook" the other, anything else is zero. */
    static class KeywordEmbedder implements EmbeddingClient {
        int calls;

        @Override
        public float[] embed(String text) {
            calls++;
            String lower = text.toLowerCase();
            if (lower.contains("space")) {
                return new float[] {1f, 0f};
            }
            if (lower.contains("cook")) {
                return new float[] {0f, 1f};
            }
            return new float[] {0f, 0f};
        }
    }

    static class RecordingGenerator implements AnswerGenerator {
        String lastQuestion;
        List<ScoredDocument> lastContext;
        boolean fail;

        @Override
        public String generate(String question, List<ScoredDocument> context) {
            if (fail) {
                throw new IllegalStateException("model unavailable");
            }
            lastQuestion = question;
            lastContext = context;
            return "LLM says hi";
        }

        @Override
        public String name() {
            return "stub-llm";
        }
    }

    private static TitleDto title(String id, String name, String description) {
        return new TitleDto(id, name, description, "Sci-Fi", 2024);
    }

    private FakeCatalog catalog;
    private KeywordEmbedder embedder;
    private InMemoryVectorStore store;
    private RecordingGenerator generator;
    private RagService service;

    @BeforeEach
    void setUp() {
        catalog = new FakeCatalog();
        catalog.titles.add(title("t1", "Orbit Break", "Astronauts in space race to fix a signal."));
        catalog.titles.add(title("t2", "Kitchen Rivals", "A cook-off between chefs."));
        embedder = new KeywordEmbedder();
        store = new InMemoryVectorStore();
        generator = new RecordingGenerator();
        service = new RagService(catalog, embedder, store, generator, new ExtractiveAnswerGenerator(), 3, 0.1);
    }

    @Test
    void indexesLazilyThenAnswersFromTheRetrievedTitles() {
        Answer answer = service.ask("a space mission");

        assertThat(answer.answer()).isEqualTo("LLM says hi");
        assertThat(answer.mode()).isEqualTo("stub-llm");
        assertThat(answer.sources()).extracting(Answer.Source::name).containsExactly("Orbit Break");
        assertThat(generator.lastContext).hasSize(1);
        assertThat(embedder.calls).isEqualTo(3); // two titles + the question
    }

    @Test
    void doesNotCallTheModelWhenNothingMatches() {
        Answer answer = service.ask("something unrelated");

        assertThat(answer.sources()).isEmpty();
        assertThat(answer.answer()).contains("couldn't find");
        assertThat(answer.mode()).isEqualTo("no-match");
        assertThat(generator.lastQuestion).isNull();
    }

    @Test
    void fallsBackToTheLocalAnswerWhenTheModelFails() {
        generator.fail = true;

        Answer answer = service.ask("a space mission");

        assertThat(answer.mode()).isEqualTo("extractive-fallback");
        assertThat(answer.answer()).contains("Orbit Break");
        assertThat(answer.sources()).hasSize(1);
    }

    @Test
    void reindexOnlyEmbedsChangedTitlesAndDropsDeletedOnes() {
        service.ask("a space mission");
        assertThat(embedder.calls).isEqualTo(3);

        assertThat(service.reindex()).isEqualTo(2);
        assertThat(embedder.calls).isEqualTo(3); // nothing changed, nothing re-embedded

        catalog.titles.set(0, title("t1", "Orbit Break", "Astronauts in space, now with a twist."));
        catalog.titles.remove(1);

        assertThat(service.reindex()).isEqualTo(1);
        assertThat(embedder.calls).isEqualTo(4); // only the changed title
        assertThat(service.ask("cooking competition").sources()).isEmpty();
    }

    @Test
    void reportsUnavailableWhenTheCatalogIsDownAndNothingIsIndexed() {
        catalog.down = true;

        assertThatThrownBy(() -> service.ask("a space mission")).isInstanceOf(AssistantUnavailableException.class);
    }
}
