package com.streamforge.assistant.store;

import com.streamforge.assistant.model.ScoredDocument;
import com.streamforge.assistant.model.TitleDocument;
import java.util.List;

public interface VectorStore {
    void put(String id, TitleDocument document, float[] vector);

    void remove(String id);

    int size();

    /** The {@code k} documents most similar to the query, best first. Vectors are unit length, so score = cosine. */
    List<ScoredDocument> search(float[] query, int k);
}
