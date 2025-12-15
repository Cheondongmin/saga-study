package com.example.saga.common;

import com.example.saga.domain.order.Order;
import com.example.saga.domain.order.OrderService;
import com.example.saga.saga.choreography.handlers.OrderEventHandler;
import com.example.saga.saga.orchestration.OrderSagaContext;
import com.example.saga.saga.orchestration.OrderSagaOrchestrator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderSagaOrchestrator orchestrator;
    private final OrderEventHandler orderEventHandler;
    private final OrderService orderService;

    /**
     * Orchestration 방식으로 주문 생성
     *
     * 중앙 오케스트레이터가 모든 단계를 순차적으로 실행합니다.
     * 실패 시 오케스트레이터가 역순으로 보상 트랜잭션을 실행합니다.
     */
    @PostMapping("/orchestration")
    public ResponseEntity<Map<String, Object>> createOrderWithOrchestration(
            @Valid @RequestBody OrderRequest request) {

        log.info("\n\n");
        log.info("############################################################");
        log.info("#     [Orchestration 방식] 주문 요청 수신                    #");
        log.info("############################################################");

        OrderSagaContext context = OrderSagaContext.builder()
                .customerId(request.getCustomerId())
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .totalAmount(request.getTotalAmount())
                .build();

        OrderSagaOrchestrator.OrderSagaResult result = orchestrator.execute(context);

        if (result.success()) {
            Order order = orderService.findById(result.orderId());
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", result.message(),
                    "orderId", result.orderId(),
                    "orderStatus", order.getStatus()
            ));
        } else {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", result.message(),
                    "orderId", result.orderId() != null ? result.orderId() : "N/A"
            ));
        }
    }

    /**
     * Choreography 방식으로 주문 생성
     *
     * 각 서비스가 이벤트를 발행하고, 다음 서비스가 이벤트를 수신하여 처리합니다.
     * 실패 시 각 서비스가 독립적으로 보상 이벤트에 반응합니다.
     */
    @PostMapping("/choreography")
    public ResponseEntity<Map<String, Object>> createOrderWithChoreography(
            @Valid @RequestBody OrderRequest request) {

        log.info("\n\n");
        log.info("############################################################");
        log.info("#     [Choreography 방식] 주문 요청 수신                     #");
        log.info("############################################################");

        Order order = orderEventHandler.createOrderAndPublishEvent(
                request.getCustomerId(),
                request.getProductId(),
                request.getQuantity(),
                request.getTotalAmount()
        );

        // 비동기 이벤트 처리 후 결과 조회 (실제로는 WebSocket 등으로 알림)
        // 여기서는 Spring Event가 동기적으로 처리되므로 바로 결과 확인 가능
        Order updatedOrder = orderService.findById(order.getId());

        return ResponseEntity.ok(Map.of(
                "orderId", order.getId(),
                "orderStatus", updatedOrder.getStatus(),
                "message", getStatusMessage(updatedOrder)
        ));
    }

    /**
     * 주문 상태 조회
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrder(@PathVariable Long orderId) {
        Order order = orderService.findById(orderId);
        return ResponseEntity.ok(Map.of(
                "orderId", order.getId(),
                "productId", order.getProductId(),
                "quantity", order.getQuantity(),
                "totalAmount", order.getTotalAmount(),
                "status", order.getStatus(),
                "failureReason", order.getFailureReason() != null ? order.getFailureReason() : ""
        ));
    }

    private String getStatusMessage(Order order) {
        return switch (order.getStatus()) {
            case COMPLETED -> "주문이 성공적으로 완료되었습니다.";
            case REJECTED -> "주문이 거부되었습니다: " + order.getFailureReason();
            case CANCELLED -> "주문이 취소되었습니다: " + order.getFailureReason();
            default -> "주문 처리 중입니다.";
        };
    }
}