package com.example.saga.saga.orchestration.steps;

import com.example.saga.domain.order.Order;
import com.example.saga.domain.order.OrderService;
import com.example.saga.saga.orchestration.OrderSagaContext;
import com.example.saga.saga.orchestration.SagaStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Step 1: 주문 생성
 *
 * 보상 트랜잭션: 주문 취소
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateOrderStep implements SagaStep<OrderSagaContext> {

    private final OrderService orderService;

    @Override
    public void execute(OrderSagaContext context) {
        log.info("========== [Step 1] 주문 생성 시작 ==========");

        Order order = orderService.createOrder(
                context.getProductId(),
                context.getQuantity(),
                context.getTotalAmount(),
                context.getCustomerId()
        );

        context.setOrderId(order.getId());
        context.setOrderCreated(true);

        log.info("========== [Step 1] 주문 생성 완료: orderId={} ==========", order.getId());
    }

    @Override
    public void compensate(OrderSagaContext context) {
        if (!context.isOrderCreated()) {
            log.info("[Step 1 보상] 주문이 생성되지 않아 보상 트랜잭션 스킵");
            return;
        }

        log.info("========== [Step 1 보상] 주문 취소 시작: orderId={} ==========", context.getOrderId());
        orderService.cancelOrder(context.getOrderId(), context.getFailureReason());
        log.info("========== [Step 1 보상] 주문 취소 완료 ==========");
    }

    @Override
    public String getName() {
        return "CreateOrderStep";
    }
}