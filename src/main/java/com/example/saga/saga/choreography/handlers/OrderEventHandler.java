package com.example.saga.saga.choreography.handlers;

import com.example.saga.domain.order.Order;
import com.example.saga.domain.order.OrderService;
import com.example.saga.saga.choreography.events.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 주문 이벤트 핸들러
 *
 * Choreography 패턴에서 주문 서비스의 역할:
 * 1. 주문 생성 후 OrderCreatedEvent 발행
 * 2. 결제 실패 시 주문 취소
 * 3. 재고 예약 완료 시 주문 완료 처리
 * 4. 재고 예약 실패 시 주문 취소
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventHandler {

    private final OrderService orderService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 주문 생성 및 이벤트 발행
     * 사가의 시작점
     */
    public Order createOrderAndPublishEvent(String customerId, String productId,
                                            Integer quantity, BigDecimal totalAmount) {
        log.info("╔══════════════════════════════════════════════════════════════╗");
        log.info("║       [Choreography Saga] 주문 생성 시작                       ║");
        log.info("╚══════════════════════════════════════════════════════════════╝");

        // 1. 주문 생성
        Order order = orderService.createOrder(productId, quantity, totalAmount, customerId);

        // 2. 이벤트 발행 -> 결제 서비스가 이 이벤트를 수신
        OrderCreatedEvent event = new OrderCreatedEvent(
                order.getId(), customerId, productId, quantity, totalAmount
        );
        log.info("[OrderEventHandler] OrderCreatedEvent 발행: orderId={}", order.getId());
        eventPublisher.publishEvent(event);

        return order;
    }

    /**
     * 결제 실패 이벤트 처리
     * 보상 트랜잭션: 주문 거부
     */
    @EventListener
    public void handlePaymentFailed(PaymentFailedEvent event) {
        log.info("[OrderEventHandler] PaymentFailedEvent 수신: orderId={}, reason={}",
                event.getOrderId(), event.getReason());

        // 보상 트랜잭션: 주문 거부
        orderService.rejectOrder(event.getOrderId(), event.getReason());
        log.info("[OrderEventHandler] 주문 거부 완료 (보상 트랜잭션)");
    }

    /**
     * 재고 예약 완료 이벤트 처리
     * 사가 성공: 주문 완료 처리
     */
    @EventListener
    public void handleInventoryReserved(InventoryReservedEvent event) {
        log.info("[OrderEventHandler] InventoryReservedEvent 수신: orderId={}",
                event.getOrderId());

        // 모든 단계 성공 -> 주문 완료
        orderService.completeOrder(event.getOrderId());

        log.info("╔══════════════════════════════════════════════════════════════╗");
        log.info("║       [Choreography Saga] 주문 사가 성공!                      ║");
        log.info("╚══════════════════════════════════════════════════════════════╝");
    }

    /**
     * 재고 예약 실패 이벤트 처리
     * 보상 트랜잭션: 주문 취소 (결제 환불은 PaymentEventHandler에서 처리)
     */
    @EventListener
    public void handleInventoryReservationFailed(InventoryReservationFailedEvent event) {
        log.info("[OrderEventHandler] InventoryReservationFailedEvent 수신: orderId={}, reason={}",
                event.getOrderId(), event.getReason());

        // 보상 트랜잭션: 주문 취소
        orderService.cancelOrder(event.getOrderId(), event.getReason());

        log.info("╔══════════════════════════════════════════════════════════════╗");
        log.info("║       [Choreography Saga] 주문 사가 실패 - 보상 완료           ║");
        log.info("╚══════════════════════════════════════════════════════════════╝");
    }
}