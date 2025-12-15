package com.example.saga.saga.choreography.events;

import lombok.Getter;

/**
 * 결제 실패 이벤트
 * 결제가 실패하면 발행되어 주문 서비스에서 주문을 취소합니다.
 */
@Getter
public class PaymentFailedEvent extends SagaEvent {

    private final Long orderId;
    private final String reason;

    public PaymentFailedEvent(Long orderId, String reason) {
        super();
        this.orderId = orderId;
        this.reason = reason;
    }

    @Override
    public String getEventType() {
        return "PAYMENT_FAILED";
    }
}