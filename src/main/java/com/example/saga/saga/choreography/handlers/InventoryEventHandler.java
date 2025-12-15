package com.example.saga.saga.choreography.handlers;

import com.example.saga.domain.inventory.InventoryService;
import com.example.saga.saga.choreography.events.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 재고 이벤트 핸들러
 *
 * Choreography 패턴에서 재고 서비스의 역할:
 * 1. PaymentCompletedEvent 수신 -> 재고 예약
 * 2. 재고 예약 성공 시 InventoryReservedEvent 발행
 * 3. 재고 예약 실패 시 InventoryReservationFailedEvent 발행
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventHandler {

    private final InventoryService inventoryService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 결제 완료 이벤트 처리
     * 재고 예약 후 결과에 따라 이벤트 발행
     */
    @EventListener
    public void handlePaymentCompleted(PaymentCompletedEvent event) {
        log.info("[InventoryEventHandler] PaymentCompletedEvent 수신: orderId={}, productId={}, quantity={}",
                event.getOrderId(), event.getProductId(), event.getQuantity());

        try {
            // 재고 예약
            inventoryService.reserveInventory(event.getProductId(), event.getQuantity());

            // 재고 예약 성공 -> InventoryReservedEvent 발행 -> 주문 완료
            InventoryReservedEvent reservedEvent = new InventoryReservedEvent(
                    event.getOrderId(),
                    event.getProductId(),
                    event.getQuantity()
            );
            log.info("[InventoryEventHandler] InventoryReservedEvent 발행");
            eventPublisher.publishEvent(reservedEvent);

        } catch (InventoryService.InsufficientInventoryException e) {
            // 재고 부족 -> InventoryReservationFailedEvent 발행 -> 보상 트랜잭션 시작
            InventoryReservationFailedEvent failedEvent = new InventoryReservationFailedEvent(
                    event.getOrderId(),
                    event.getProductId(),
                    e.getMessage()
            );
            log.info("[InventoryEventHandler] InventoryReservationFailedEvent 발행: reason={}", e.getMessage());
            eventPublisher.publishEvent(failedEvent);
        }
    }
}