package com.streamforge.playback.api;

import com.streamforge.playback.event.PlaybackEvent;
import com.streamforge.playback.kafka.PlaybackEventProducer;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/playback")
public class PlaybackController {
    private final PlaybackEventProducer producer;

    public PlaybackController(PlaybackEventProducer producer) {
        this.producer = producer;
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void ingest(@Valid @RequestBody PlaybackEvent event) {
        producer.publish(event);
    }
}
