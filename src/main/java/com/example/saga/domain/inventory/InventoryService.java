package com.example.saga.domain.inventory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    /**
     * 재고 예약
     */
    @Transactional
    public void reserveInventory(String productId, int quantity) {
        log.info("[InventoryService] 재고 예약 시작: productId={}, quantity={}", productId, quantity);

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다: " + productId));

        boolean reserved = inventory.reserve(quantity);
        if (!reserved) {
            log.error("[InventoryService] 재고 부족: productId={}, available={}, requested={}",
                    productId, inventory.getAvailableQuantity(), quantity);
            throw new InsufficientInventoryException(
                    "재고 부족: 가용 재고=" + inventory.getAvailableQuantity() + ", 요청 수량=" + quantity);
        }

        log.info("[InventoryService] 재고 예약 완료: productId={}, reservedQty={}, availableQty={}",
                productId, quantity, inventory.getAvailableQuantity());
    }

    /**
     * 재고 확정 (예약된 수량을 실제로 차감)
     */
    @Transactional
    public void confirmInventory(String productId, int quantity) {
        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다: " + productId));

        inventory.confirm(quantity);
        log.info("[InventoryService] 재고 확정: productId={}, confirmedQty={}", productId, quantity);
    }

    /**
     * 보상 트랜잭션: 예약 취소 (재고 복구)
     */
    @Transactional
    public void cancelReservation(String productId, int quantity) {
        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다: " + productId));

        inventory.cancelReservation(quantity);
        log.info("[InventoryService] 재고 예약 취소 (보상 트랜잭션): productId={}, cancelledQty={}, availableQty={}",
                productId, quantity, inventory.getAvailableQuantity());
    }

    /**
     * 초기 재고 데이터 설정 (테스트용)
     */
    @Transactional
    public Inventory initializeInventory(String productId, String productName, int quantity) {
        return inventoryRepository.findByProductId(productId)
                .orElseGet(() -> {
                    Inventory inventory = Inventory.builder()
                            .productId(productId)
                            .productName(productName)
                            .quantity(quantity)
                            .build();
                    return inventoryRepository.save(inventory);
                });
    }

    @Transactional(readOnly = true)
    public Inventory findByProductId(String productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다: " + productId));
    }

    public static class InsufficientInventoryException extends RuntimeException {
        public InsufficientInventoryException(String message) {
            super(message);
        }
    }
}