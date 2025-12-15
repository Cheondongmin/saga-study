package com.example.saga.saga.choreography;

import com.example.saga.domain.inventory.Inventory;
import com.example.saga.domain.inventory.InventoryService;
import com.example.saga.domain.order.Order;
import com.example.saga.domain.order.OrderService;
import com.example.saga.domain.order.OrderStatus;
import com.example.saga.saga.choreography.handlers.OrderEventHandler;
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
class ChoreographySagaTest {

    @Autowired
    private OrderEventHandler orderEventHandler;

    @Autowired
    private OrderService orderService;

    @Autowired
    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        // 테스트용 재고 초기화
        inventoryService.initializeInventory("CHOREO-PRODUCT-001", "코레오 테스트 상품", 100);
        inventoryService.initializeInventory("CHOREO-PRODUCT-002", "코레오 재고 부족 상품", 3);
    }

    @Test
    @DisplayName("Choreography 사가 - 성공 시나리오: 이벤트 체인 완료")
    void successScenario() {
        // given & when
        Order order = orderEventHandler.createOrderAndPublishEvent(
                "CUSTOMER-001",
                "CHOREO-PRODUCT-001",
                2,
                new BigDecimal("5000")
        );

        // then - Spring Event는 동기적으로 처리되므로 바로 결과 확인 가능
        Order completedOrder = orderService.findById(order.getId());
        assertThat(completedOrder.getStatus()).isEqualTo(OrderStatus.COMPLETED);

        // 재고 확인
        Inventory inventory = inventoryService.findByProductId("CHOREO-PRODUCT-001");
        assertThat(inventory.getReservedQuantity()).isEqualTo(2);
    }

    @Test
    @DisplayName("Choreography 사가 - 실패 시나리오: 결제 실패로 주문 거부")
    void failureScenario_PaymentFailed() {
        // given & when
        Order order = orderEventHandler.createOrderAndPublishEvent(
                "CUSTOMER-001",
                "CHOREO-PRODUCT-001",
                1,
                new BigDecimal("15000") // 결제 한도 초과
        );

        // then
        Order rejectedOrder = orderService.findById(order.getId());
        assertThat(rejectedOrder.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(rejectedOrder.getFailureReason()).contains("결제 한도 초과");
    }

    @Test
    @DisplayName("Choreography 사가 - 실패 시나리오: 재고 부족으로 보상 트랜잭션 실행")
    void failureScenario_InsufficientInventory() {
        // given & when
        Order order = orderEventHandler.createOrderAndPublishEvent(
                "CUSTOMER-001",
                "CHOREO-PRODUCT-002",
                10, // 재고보다 많은 수량
                new BigDecimal("5000")
        );

        // then
        Order cancelledOrder = orderService.findById(order.getId());
        assertThat(cancelledOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelledOrder.getFailureReason()).contains("재고 부족");
    }
}