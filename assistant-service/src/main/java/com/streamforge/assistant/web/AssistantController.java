package com.streamforge.assistant.web;

import com.streamforge.assistant.model.Answer;
import com.streamforge.assistant.model.AskRequest;
import com.streamforge.assistant.rag.RagService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {
    private final RagService rag;

    public AssistantController(RagService rag) {
        this.rag = rag;
    }

    @PostMapping("/ask")
    public Answer ask(@Valid @RequestBody AskRequest request) {
        return rag.ask(request.question());
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return rag.status();
    }
}
