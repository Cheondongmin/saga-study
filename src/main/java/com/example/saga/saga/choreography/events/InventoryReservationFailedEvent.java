package com.example.saga.saga.choreography.events;

import lombok.Getter;

/**
 * 재고 예약 실패 이벤트
 * 재고 예약이 실패하면 발행되어 결제를 환불하고 주문을 취소합니다.
 */
@Getter
public class InventoryReservationFailedEvent extends SagaEvent {

    private final Long orderId;
    private final String productId;
    private final String reason;

    public InventoryReservationFailedEvent(Long orderId, String productId, String reason) {
        super();
        this.orderId = orderId;
        this.productId = productId;
        this.reason = reason;
    }

    @Override
    public String getEventType() {
        return "INVENTORY_RESERVATION_FAILED";
    }
}