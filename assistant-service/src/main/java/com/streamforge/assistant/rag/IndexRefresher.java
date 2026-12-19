package com.streamforge.assistant.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Keeps the index in step with the catalog. Only new or changed titles are re-embedded. */
@Component
public class IndexRefresher {
    private static final Logger log = LoggerFactory.getLogger(IndexRefresher.class);
    private final RagService rag;

    public IndexRefresher(RagService rag) {
        this.rag = rag;
    }

    @Scheduled(initialDelayString = "${assistant.rag.refresh-initial-delay-ms:5000}",
            fixedDelayString = "${assistant.rag.refresh-interval-ms:60000}")
    public void refresh() {
        try {
            log.debug("Index refreshed, {} titles", rag.reindex());
        } catch (RuntimeException e) {
            log.warn("Catalog not reachable, will retry: {}", e.getMessage());
        }
    }
}
