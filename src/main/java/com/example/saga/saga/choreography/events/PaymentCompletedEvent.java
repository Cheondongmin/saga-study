package com.example.saga.saga.choreography.events;

import lombok.Getter;

import java.math.BigDecimal;

/**
 * 결제 완료 이벤트
 * 결제가 완료되면 발행되어 재고 서비스에서 처리합니다.
 */
@Getter
public class PaymentCompletedEvent extends SagaEvent {

    private final Long orderId;
    private final Long paymentId;
    private final String productId;
    private final Integer quantity;
    private final BigDecimal amount;

    public PaymentCompletedEvent(Long orderId, Long paymentId, String productId,
                                 Integer quantity, BigDecimal amount) {
        super();
        this.orderId = orderId;
        this.paymentId = paymentId;
        this.productId = productId;
        this.quantity = quantity;
        this.amount = amount;
    }

    @Override
    public String getEventType() {
        return "PAYMENT_COMPLETED";
    }
}