package com.example.saga.saga.orchestration;

import com.example.saga.domain.order.OrderService;
import com.example.saga.saga.orchestration.steps.CreateOrderStep;
import com.example.saga.saga.orchestration.steps.ProcessPaymentStep;
import com.example.saga.saga.orchestration.steps.ReserveInventoryStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 주문 사가 오케스트레이터
 *
 * Orchestration 패턴의 핵심 컴포넌트입니다.
 * 모든 사가 스텝을 순차적으로 실행하고, 실패 시 역순으로 보상 트랜잭션을 실행합니다.
 *
 * 실행 흐름:
 * 1. 주문 생성 (CreateOrderStep)
 * 2. 결제 처리 (ProcessPaymentStep)
 * 3. 재고 예약 (ReserveInventoryStep)
 *
 * 실패 시 보상 트랜잭션 (역순):
 * 3. 재고 예약 취소
 * 2. 환불 처리
 * 1. 주문 취소
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderSagaOrchestrator {

    private final CreateOrderStep createOrderStep;
    private final ProcessPaymentStep processPaymentStep;
    private final ReserveInventoryStep reserveInventoryStep;
    private final OrderService orderService;

    /**
     * 주문 사가 실행
     */
    public OrderSagaResult execute(OrderSagaContext context) {
        log.info("╔══════════════════════════════════════════════════════════════╗");
        log.info("║       [Orchestration Saga] 주문 사가 시작                       ║");
        log.info("╚══════════════════════════════════════════════════════════════╝");
        log.info("고객: {}, 상품: {}, 수량: {}, 금액: {}",
                context.getCustomerId(), context.getProductId(),
                context.getQuantity(), context.getTotalAmount());

        // 실행할 스텝들 정의
        List<SagaStep<OrderSagaContext>> steps = List.of(
                createOrderStep,
                processPaymentStep,
                reserveInventoryStep
        );

        // 실행 완료된 스텝들 (보상 트랜잭션 실행 대상)
        List<SagaStep<OrderSagaContext>> completedSteps = new ArrayList<>();

        try {
            // 각 스텝 순차 실행
            for (SagaStep<OrderSagaContext> step : steps) {
                log.info("\n>>> {} 실행 중...", step.getName());
                step.execute(context);
                completedSteps.add(step);
            }

            // 모든 스텝 성공 시 주문 완료 처리
            orderService.completeOrder(context.getOrderId());

            log.info("╔══════════════════════════════════════════════════════════════╗");
            log.info("║       [Orchestration Saga] 주문 사가 성공!                    ║");
            log.info("╚══════════════════════════════════════════════════════════════╝");

            return OrderSagaResult.success(context.getOrderId());

        } catch (Exception e) {
            // 실패 정보 기록
            context.setFailureReason(e.getMessage());
            context.setFailedStep(completedSteps.isEmpty() ? "unknown" :
                    completedSteps.get(completedSteps.size() - 1).getName());

            log.error("╔══════════════════════════════════════════════════════════════╗");
            log.error("║       [Orchestration Saga] 사가 실패 - 보상 트랜잭션 시작     ║");
            log.error("╚══════════════════════════════════════════════════════════════╝");
            log.error("실패 원인: {}", e.getMessage());

            // 역순으로 보상 트랜잭션 실행
            compensate(context, completedSteps);

            log.info("╔══════════════════════════════════════════════════════════════╗");
            log.info("║       [Orchestration Saga] 보상 트랜잭션 완료                 ║");
            log.info("╚══════════════════════════════════════════════════════════════╝");

            return OrderSagaResult.failure(context.getOrderId(), e.getMessage());
        }
    }

    /**
     * 보상 트랜잭션 실행 (역순)
     */
    private void compensate(OrderSagaContext context, List<SagaStep<OrderSagaContext>> completedSteps) {
        log.info("\n=== 보상 트랜잭션 시작 ({}개 스텝) ===", completedSteps.size());

        // 역순으로 보상 트랜잭션 실행
        for (int i = completedSteps.size() - 1; i >= 0; i--) {
            SagaStep<OrderSagaContext> step = completedSteps.get(i);
            try {
                log.info("\n<<< {} 보상 트랜잭션 실행 중...", step.getName());
                step.compensate(context);
            } catch (Exception compensateException) {
                // 보상 트랜잭션 실패는 로깅만 하고 계속 진행
                // 실제 환경에서는 재시도 로직, Dead Letter Queue 등이 필요
                log.error("보상 트랜잭션 실패: {} - {}", step.getName(), compensateException.getMessage());
            }
        }
    }

    /**
     * 사가 실행 결과
     */
    public record OrderSagaResult(
            boolean success,
            Long orderId,
            String message
    ) {
        public static OrderSagaResult success(Long orderId) {
            return new OrderSagaResult(true, orderId, "주문이 성공적으로 완료되었습니다.");
        }

        public static OrderSagaResult failure(Long orderId, String reason) {
            return new OrderSagaResult(false, orderId, "주문 실패: " + reason);
        }
    }
}