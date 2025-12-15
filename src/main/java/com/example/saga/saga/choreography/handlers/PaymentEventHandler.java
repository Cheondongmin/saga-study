package com.example.saga.saga.choreography.handlers;

import com.example.saga.domain.payment.Payment;
import com.example.saga.domain.payment.PaymentService;
import com.example.saga.saga.choreography.events.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 결제 이벤트 핸들러
 *
 * Choreography 패턴에서 결제 서비스의 역할:
 * 1. OrderCreatedEvent 수신 -> 결제 처리
 * 2. 결제 성공 시 PaymentCompletedEvent 발행
 * 3. 결제 실패 시 PaymentFailedEvent 발행
 * 4. InventoryReservationFailedEvent 수신 -> 환불 처리
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventHandler {

    private final PaymentService paymentService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 주문 생성 이벤트 처리
     * 결제 처리 후 결과에 따라 이벤트 발행
     */
    @EventListener
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("[PaymentEventHandler] OrderCreatedEvent 수신: orderId={}, amount={}",
                event.getOrderId(), event.getTotalAmount());

        try {
            // 결제 처리
            Payment payment = paymentService.processPayment(
                    event.getOrderId(),
                    event.getCustomerId(),
                    event.getTotalAmount()
            );

            // 결제 성공 -> PaymentCompletedEvent 발행 -> 재고 서비스가 수신
            PaymentCompletedEvent completedEvent = new PaymentCompletedEvent(
                    event.getOrderId(),
                    payment.getId(),
                    event.getProductId(),
                    event.getQuantity(),
                    event.getTotalAmount()
            );
            log.info("[PaymentEventHandler] PaymentCompletedEvent 발행: paymentId={}", payment.getId());
            eventPublisher.publishEvent(completedEvent);

        } catch (PaymentService.PaymentFailedException e) {
            // 결제 실패 -> PaymentFailedEvent 발행 -> 주문 서비스가 수신
            PaymentFailedEvent failedEvent = new PaymentFailedEvent(
                    event.getOrderId(),
                    e.getMessage()
            );
            log.info("[PaymentEventHandler] PaymentFailedEvent 발행: reason={}", e.getMessage());
            eventPublisher.publishEvent(failedEvent);
        }
    }

    /**
     * 재고 예약 실패 이벤트 처리
     * 보상 트랜잭션: 환불 처리
     */
    @EventListener
    public void handleInventoryReservationFailed(InventoryReservationFailedEvent event) {
        log.info("[PaymentEventHandler] InventoryReservationFailedEvent 수신: orderId={}, reason={}",
                event.getOrderId(), event.getReason());

        // 보상 트랜잭션: 환불
        try {
            paymentService.refundPayment(event.getOrderId(), event.getReason());
            log.info("[PaymentEventHandler] 환불 처리 완료 (보상 트랜잭션)");
        } catch (Exception e) {
            log.error("[PaymentEventHandler] 환불 처리 실패: {}", e.getMessage());
            // 실제 환경에서는 재시도 로직 또는 DLQ 처리 필요
        }
    }
}