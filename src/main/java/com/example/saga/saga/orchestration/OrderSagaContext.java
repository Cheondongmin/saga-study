package com.example.saga.saga.orchestration;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 주문 사가의 컨텍스트
 * 사가 실행 중 각 스텝 간에 데이터를 공유하기 위한 객체
 */
@Data
@Builder
public class OrderSagaContext {

    // 입력 데이터
    private String customerId;
    private String productId;
    private Integer quantity;
    private BigDecimal totalAmount;

    // 각 스텝에서 생성되는 데이터
    private Long orderId;
    private Long paymentId;

    // 실행 상태
    private boolean orderCreated;
    private boolean paymentCompleted;
    private boolean inventoryReserved;

    // 실패 정보
    private String failureReason;
    private String failedStep;
}