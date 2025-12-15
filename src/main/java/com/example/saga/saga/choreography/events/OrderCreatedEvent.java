package com.example.saga.saga.choreography.events;

import lombok.Getter;

import java.math.BigDecimal;

/**
 * 주문 생성 이벤트
 * 주문이 생성되면 발행되어 결제 서비스에서 처리합니다.
 */
@Getter
public class OrderCreatedEvent extends SagaEvent {

    private final Long orderId;
    private final String customerId;
    private final String productId;
    private final Integer quantity;
    private final BigDecimal totalAmount;

    public OrderCreatedEvent(Long orderId, String customerId, String productId,
                             Integer quantity, BigDecimal totalAmount) {
        super();
        this.orderId = orderId;
        this.customerId = customerId;
        this.productId = productId;
        this.quantity = quantity;
        this.totalAmount = totalAmount;
    }

    @Override
    public String getEventType() {
        return "ORDER_CREATED";
    }
}