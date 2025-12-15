package com.example.saga.saga.orchestration;

import com.example.saga.domain.inventory.Inventory;
import com.example.saga.domain.inventory.InventoryService;
import com.example.saga.domain.order.Order;
import com.example.saga.domain.order.OrderService;
import com.example.saga.domain.order.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class OrderSagaOrchestratorTest {

    @Autowired
    private OrderSagaOrchestrator orchestrator;

    @Autowired
    private OrderService orderService;

    @Autowired
    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        // 테스트용 재고 초기화
        inventoryService.initializeInventory("TEST-PRODUCT-001", "테스트 상품", 100);
        inventoryService.initializeInventory("TEST-PRODUCT-002", "재고 부족 상품", 3);
    }

    @Test
    @DisplayName("Orchestration 사가 - 성공 시나리오: 모든 단계 성공")
    void successScenario() {
        // given
        OrderSagaContext context = OrderSagaContext.builder()
                .customerId("CUSTOMER-001")
                .productId("TEST-PRODUCT-001")
                .quantity(2)
                .totalAmount(new BigDecimal("5000"))
                .build();

        // when
        OrderSagaOrchestrator.OrderSagaResult result = orchestrator.execute(context);

        // then
        assertThat(result.success()).isTrue();
        assertThat(result.orderId()).isNotNull();

        // 주문 상태 확인
        Order order = orderService.findById(result.orderId());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);

        // 재고 확인
        Inventory inventory = inventoryService.findByProductId("TEST-PRODUCT-001");
        assertThat(inventory.getReservedQuantity()).isEqualTo(2);
    }

    @Test
    @DisplayName("Orchestration 사가 - 실패 시나리오: 결제 한도 초과")
    void failureScenario_PaymentFailed() {
        // given
        OrderSagaContext context = OrderSagaContext.builder()
                .customerId("CUSTOMER-001")
                .productId("TEST-PRODUCT-001")
                .quantity(1)
                .totalAmount(new BigDecimal("15000")) // 결제 한도 초과
                .build();

        // when
        OrderSagaOrchestrator.OrderSagaResult result = orchestrator.execute(context);

        // then
        assertThat(result.success()).isFalse();
        assertThat(result.message()).contains("결제 한도 초과");

        // 주문 상태 확인 (보상 트랜잭션으로 취소됨)
        Order order = orderService.findById(result.orderId());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    @DisplayName("Orchestration 사가 - 실패 시나리오: 재고 부족")
    void failureScenario_InsufficientInventory() {
        // given
        OrderSagaContext context = OrderSagaContext.builder()
                .customerId("CUSTOMER-001")
                .productId("TEST-PRODUCT-002")
                .quantity(10) // 재고보다 많은 수량
                .totalAmount(new BigDecimal("5000"))
                .build();

        // when
        OrderSagaOrchestrator.OrderSagaResult result = orchestrator.execute(context);

        // then
        assertThat(result.success()).isFalse();
        assertThat(result.message()).contains("재고 부족");

        // 주문 상태 확인 (보상 트랜잭션으로 취소됨)
        Order order = orderService.findById(result.orderId());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }
}