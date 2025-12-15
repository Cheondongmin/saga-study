package com.example.saga.domain.payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;

    /**
     * 결제 처리
     * 실제 환경에서는 PG사 연동 등이 이루어집니다.
     */
    @Transactional
    public Payment processPayment(Long orderId, String customerId, BigDecimal amount) {
        log.info("[PaymentService] 결제 처리 시작: orderId={}, customerId={}, amount={}",
                orderId, customerId, amount);

        Payment payment = Payment.builder()
                .orderId(orderId)
                .customerId(customerId)
                .amount(amount)
                .build();

        // 시뮬레이션: 10000원 이상 결제는 실패 (테스트용)
        if (amount.compareTo(new BigDecimal("10000")) > 0) {
            payment.fail("결제 한도 초과");
            paymentRepository.save(payment);
            log.error("[PaymentService] 결제 실패: orderId={}, reason=결제 한도 초과", orderId);
            throw new PaymentFailedException("결제 한도 초과: " + amount);
        }

        payment.complete();
        Payment savedPayment = paymentRepository.save(payment);
        log.info("[PaymentService] 결제 완료: paymentId={}, orderId={}", savedPayment.getId(), orderId);
        return savedPayment;
    }

    /**
     * 보상 트랜잭션: 환불 처리
     */
    @Transactional
    public void refundPayment(Long orderId, String reason) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("결제 정보를 찾을 수 없습니다: orderId=" + orderId));

        payment.refund(reason);
        log.info("[PaymentService] 환불 처리 (보상 트랜잭션): paymentId={}, orderId={}, reason={}",
                payment.getId(), orderId, reason);
    }

    public static class PaymentFailedException extends RuntimeException {
        public PaymentFailedException(String message) {
            super(message);
        }
    }
}