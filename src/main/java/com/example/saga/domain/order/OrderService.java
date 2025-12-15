package com.example.saga.domain.order;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;

    @Transactional
    public Order createOrder(String productId, Integer quantity, BigDecimal totalAmount, String customerId) {
        Order order = Order.builder()
                .productId(productId)
                .quantity(quantity)
                .totalAmount(totalAmount)
                .customerId(customerId)
                .build();

        Order savedOrder = orderRepository.save(order);
        log.info("[OrderService] 주문 생성 완료: orderId={}, status={}", savedOrder.getId(), savedOrder.getStatus());
        return savedOrder;
    }

    @Transactional
    public void approveOrder(Long orderId) {
        Order order = findById(orderId);
        order.approve();
        log.info("[OrderService] 주문 승인: orderId={}, status={}", orderId, order.getStatus());
    }

    @Transactional
    public void rejectOrder(Long orderId, String reason) {
        Order order = findById(orderId);
        order.reject(reason);
        log.info("[OrderService] 주문 거부: orderId={}, reason={}", orderId, reason);
    }

    /**
     * 보상 트랜잭션: 주문 취소
     */
    @Transactional
    public void cancelOrder(Long orderId, String reason) {
        Order order = findById(orderId);
        order.cancel(reason);
        log.info("[OrderService] 주문 취소 (보상 트랜잭션): orderId={}, reason={}", orderId, reason);
    }

    @Transactional
    public void completeOrder(Long orderId) {
        Order order = findById(orderId);
        order.complete();
        log.info("[OrderService] 주문 완료: orderId={}, status={}", orderId, order.getStatus());
    }

    @Transactional(readOnly = true)
    public Order findById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문을 찾을 수 없습니다: " + orderId));
    }
}