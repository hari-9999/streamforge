package com.streamforge.assistant.llm;

import com.streamforge.assistant.model.ScoredDocument;
import com.streamforge.assistant.model.TitleDocument;
import java.util.List;
import org.springframework.stereotype.Component;

/** Answers without any model: lists the best matches with the first sentence of each description. */
@Component
public class ExtractiveAnswerGenerator implements AnswerGenerator {

    @Override
    public String generate(String question, List<ScoredDocument> context) {
        StringBuilder answer = new StringBuilder("Here are the closest matches in the catalog:");
        int number = 1;
        for (ScoredDocument hit : context) {
            TitleDocument document = hit.document();
            answer.append('\n').append(number++).append(". ").append(document.summary());
            String blurb = firstSentence(document.description());
            if (!blurb.isEmpty()) {
                answer.append(" - ").append(blurb);
            }
        }
        return answer.toString();
    }

    @Override
    public String name() {
        return "extractive";
    }

    private static String firstSentence(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        int end = -1;
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c == '.' || c == '!' || c == '?') {
                end = i + 1;
                break;
            }
        }
        String sentence = end > 0 ? trimmed.substring(0, end) : trimmed;
        return sentence.length() > 160 ? sentence.substring(0, 157) + "..." : sentence;
    }
}
