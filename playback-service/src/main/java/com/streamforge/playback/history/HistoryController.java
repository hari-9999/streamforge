package com.streamforge.playback.history;

import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/history")
public class HistoryController {
    private final WatchEventRepository repository;

    public HistoryController(WatchEventRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{userId}")
    public List<WatchEvent> history(@PathVariable UUID userId) {
        return repository.findByUserIdOrderByOccurredAtDesc(userId);
    }
}
