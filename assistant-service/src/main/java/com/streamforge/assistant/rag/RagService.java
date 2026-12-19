package com.streamforge.assistant.rag;

import com.streamforge.assistant.catalog.CatalogSource;
import com.streamforge.assistant.embedding.EmbeddingClient;
import com.streamforge.assistant.llm.AnswerGenerator;
import com.streamforge.assistant.llm.ExtractiveAnswerGenerator;
import com.streamforge.assistant.model.Answer;
import com.streamforge.assistant.model.ScoredDocument;
import com.streamforge.assistant.model.TitleDocument;
import com.streamforge.assistant.model.TitleDto;
import com.streamforge.assistant.store.VectorStore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Retrieval-augmented generation over the catalog: index titles, retrieve the best matches, then answer. */
@Service
public class RagService {
    private static final Logger log = LoggerFactory.getLogger(RagService.class);
    static final String NO_MATCH = "I couldn't find anything in the catalog that matches that. "
            + "Try describing a genre, a theme, or a title name.";

    private final CatalogSource catalog;
    private final EmbeddingClient embedder;
    private final VectorStore store;
    private final AnswerGenerator generator;
    private final ExtractiveAnswerGenerator fallback;
    private final int topK;
    private final double minScore;
    private final Map<String, String> indexedText = new HashMap<>();

    public RagService(CatalogSource catalog, EmbeddingClient embedder, VectorStore store,
                      AnswerGenerator generator, ExtractiveAnswerGenerator fallback,
                      @Value("${assistant.rag.top-k:3}") int topK,
                      @Value("${assistant.rag.min-score:0.10}") double minScore) {
        this.catalog = catalog;
        this.embedder = embedder;
        this.store = store;
        this.generator = generator;
        this.fallback = fallback;
        this.topK = topK;
        this.minScore = minScore;
    }

    public Answer ask(String question) {
        ensureIndexed();

        List<ScoredDocument> hits = store.search(embedder.embed(question), topK).stream()
                .filter(hit -> hit.score() >= minScore)
                .toList();
        if (hits.isEmpty()) {
            return new Answer(NO_MATCH, List.of(), "no-match");
        }

        String text;
        String mode;
        try {
            text = generator.generate(question, hits);
            mode = generator.name();
        } catch (RuntimeException e) {
            log.warn("{} generator failed ({}); using the local extractive answer", generator.name(), e.getMessage());
            text = fallback.generate(question, hits);
            mode = fallback.name() + "-fallback";
        }
        return new Answer(text, hits.stream().map(RagService::toSource).toList(), mode);
    }

    /** Embeds new or changed titles, drops deleted ones, and leaves unchanged titles alone. Returns the index size. */
    public synchronized int reindex() {
        List<TitleDto> titles = catalog.listTitles();
        Set<String> present = new HashSet<>();
        for (TitleDto title : titles) {
            present.add(title.id());
            TitleDocument document = TitleDocument.from(title);
            String text = document.embeddingText();
            if (!text.equals(indexedText.get(title.id()))) {
                store.put(title.id(), document, embedder.embed(text));
                indexedText.put(title.id(), text);
            }
        }
        for (String id : new ArrayList<>(indexedText.keySet())) {
            if (!present.contains(id)) {
                store.remove(id);
                indexedText.remove(id);
            }
        }
        return store.size();
    }

    public Map<String, Object> status() {
        return Map.of("indexedTitles", store.size(), "answerMode", generator.name());
    }

    private void ensureIndexed() {
        if (store.size() > 0) {
            return;
        }
        try {
            reindex();
        } catch (RuntimeException e) {
            throw new AssistantUnavailableException("The catalog is not reachable, so there is nothing to search yet", e);
        }
    }

    private static Answer.Source toSource(ScoredDocument hit) {
        TitleDocument document = hit.document();
        double score = Math.round(hit.score() * 1000.0) / 1000.0;
        return new Answer.Source(document.titleId(), document.name(), document.genre(), document.releaseYear(), score);
    }
}
