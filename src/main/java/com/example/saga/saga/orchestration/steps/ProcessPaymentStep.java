package com.example.saga.saga.orchestration.steps;

import com.example.saga.domain.payment.Payment;
import com.example.saga.domain.payment.PaymentService;
import com.example.saga.saga.orchestration.OrderSagaContext;
import com.example.saga.saga.orchestration.SagaStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Step 2: 결제 처리
 *
 * 보상 트랜잭션: 환불
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessPaymentStep implements SagaStep<OrderSagaContext> {

    private final PaymentService paymentService;

    @Override
    public void execute(OrderSagaContext context) {
        log.info("========== [Step 2] 결제 처리 시작 ==========");

        Payment payment = paymentService.processPayment(
                context.getOrderId(),
                context.getCustomerId(),
                context.getTotalAmount()
        );

        context.setPaymentId(payment.getId());
        context.setPaymentCompleted(true);

        log.info("========== [Step 2] 결제 처리 완료: paymentId={} ==========", payment.getId());
    }

    @Override
    public void compensate(OrderSagaContext context) {
        if (!context.isPaymentCompleted()) {
            log.info("[Step 2 보상] 결제가 완료되지 않아 보상 트랜잭션 스킵");
            return;
        }

        log.info("========== [Step 2 보상] 환불 처리 시작: orderId={} ==========", context.getOrderId());
        paymentService.refundPayment(context.getOrderId(), context.getFailureReason());
        log.info("========== [Step 2 보상] 환불 처리 완료 ==========");
    }

    @Override
    public String getName() {
        return "ProcessPaymentStep";
    }
}