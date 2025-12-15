package com.example.saga.domain.order;

/**
 * 주문 상태
 * 사가 패턴에서 각 단계의 성공/실패에 따라 상태가 변경됩니다.
 */
public enum OrderStatus {
    PENDING,      // 주문 생성됨, 처리 대기 중
    APPROVED,     // 주문 승인됨 (결제 완료)
    REJECTED,     // 주문 거부됨 (결제 실패 등)
    CANCELLED,    // 주문 취소됨 (보상 트랜잭션 실행됨)
    COMPLETED     // 주문 완료 (모든 단계 성공)
}