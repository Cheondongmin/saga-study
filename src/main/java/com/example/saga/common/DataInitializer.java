package com.example.saga.common;

import com.example.saga.domain.inventory.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 애플리케이션 시작 시 테스트 데이터 초기화
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final InventoryService inventoryService;

    @Override
    public void run(String... args) {
        log.info("===== 테스트 데이터 초기화 시작 =====");

        // 테스트용 상품 재고 초기화
        inventoryService.initializeInventory("PRODUCT-001", "노트북", 100);
        inventoryService.initializeInventory("PRODUCT-002", "키보드", 50);
        inventoryService.initializeInventory("PRODUCT-003", "마우스", 5); // 재고 부족 테스트용

        log.info("===== 테스트 데이터 초기화 완료 =====");
        log.info("");
        log.info("========================================");
        log.info("  사가 패턴 예시 애플리케이션 시작!");
        log.info("========================================");
        log.info("");
        log.info("테스트 API:");
        log.info("  [Orchestration] POST /api/orders/orchestration");
        log.info("  [Choreography]  POST /api/orders/choreography");
        log.info("");
        log.info("테스트 시나리오:");
        log.info("  1. 성공: productId=PRODUCT-001, quantity=1, totalAmount=5000");
        log.info("  2. 결제 실패: totalAmount > 10000");
        log.info("  3. 재고 부족: productId=PRODUCT-003, quantity=10");
        log.info("");
    }
}