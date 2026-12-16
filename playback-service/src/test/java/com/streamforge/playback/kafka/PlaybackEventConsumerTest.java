package com.streamforge.playback.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamforge.playback.history.WatchEvent;
import com.streamforge.playback.history.WatchEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PlaybackEventConsumerTest {

    private static final String VALID = """
            {"eventId":"11111111-1111-1111-1111-111111111111",
             "userId":"22222222-2222-2222-2222-222222222222",
             "titleId":"33333333-3333-3333-3333-333333333333",
             "type":"PLAY","positionSeconds":0,"occurredAt":"2026-12-14T10:00:00Z"}
            """;

    @Mock
    WatchEventRepository repository;

    private PlaybackEventConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new PlaybackEventConsumer(repository, new ObjectMapper().findAndRegisterModules());
    }

    @Test
    void storesNewEvent() {
        when(repository.existsByEventId(any())).thenReturn(false);

        consumer.onEvent(VALID);

        verify(repository).save(any(WatchEvent.class));
    }

    @Test
    void skipsDuplicateEvent() {
        when(repository.existsByEventId(any())).thenReturn(true);

        consumer.onEvent(VALID);

        verify(repository, never()).save(any());
    }

    @Test
    void rejectsMalformedJsonWithoutTouchingDatabase() {
        assertThatThrownBy(() -> consumer.onEvent("not-json"))
                .isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsEventWithMissingFields() {
        String missingEventId = """
                {"userId":"22222222-2222-2222-2222-222222222222","type":"PLAY"}
                """;

        assertThatThrownBy(() -> consumer.onEvent(missingEventId))
                .isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void databaseFailureIsRetryableNotInvalid() {
        when(repository.existsByEventId(any())).thenReturn(false);
        when(repository.save(any(WatchEvent.class))).thenThrow(new RuntimeException("db down"));

        assertThatThrownBy(() -> consumer.onEvent(VALID))
                .isInstanceOf(RuntimeException.class)
                .isNotInstanceOf(InvalidEventException.class)
                .hasMessage("db down");
    }
}
