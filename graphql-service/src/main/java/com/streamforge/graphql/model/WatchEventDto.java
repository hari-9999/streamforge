package com.streamforge.graphql.model;

public record WatchEventDto(String eventId, String userId, String titleId, String type,
                            long positionSeconds, String occurredAt) {}
