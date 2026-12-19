package com.streamforge.assistant.llm;

import com.streamforge.assistant.model.ScoredDocument;
import java.util.List;

/** Writes the final answer from the question and the retrieved catalog entries. */
public interface AnswerGenerator {
    String generate(String question, List<ScoredDocument> context);

    String name();
}
