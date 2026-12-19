package com.streamforge.assistant.rag;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class AssistantUnavailableException extends RuntimeException {
    public AssistantUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
