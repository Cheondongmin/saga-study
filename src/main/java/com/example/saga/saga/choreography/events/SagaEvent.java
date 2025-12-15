package com.example.saga.saga.choreography.events;

import java.time.LocalDateTime;

/**
 * 사가 이벤트 기본 클래스
 * Choreography 패턴에서 서비스 간 통신에 사용됩니다.
 */
public abstract class SagaEvent {

    private final LocalDateTime timestamp;
    private final String eventId;

    protected SagaEvent() {
        this.timestamp = LocalDateTime.now();
        this.eventId = java.util.UUID.randomUUID().toString();
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getEventId() {
        return eventId;
    }

    public abstract String getEventType();
}