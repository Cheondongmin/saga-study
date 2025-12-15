package com.example.saga.saga.choreography.events;

import lombok.Getter;

/**
 * 재고 예약 완료 이벤트
 * 재고가 예약되면 발행되어 주문을 완료 처리합니다.
 */
@Getter
public class InventoryReservedEvent extends SagaEvent {

    private final Long orderId;
    private final String productId;
    private final Integer quantity;

    public InventoryReservedEvent(Long orderId, String productId, Integer quantity) {
        super();
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
    }

    @Override
    public String getEventType() {
        return "INVENTORY_RESERVED";
    }
}