package com.example.saga.domain.inventory;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 재고 엔티티
 * 사가 패턴에서 세 번째 단계를 담당합니다.
 * 실패 시 보상 트랜잭션으로 재고 복구를 수행합니다.
 */
@Entity
@Table(name = "inventories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String productId;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private Integer reservedQuantity;

    private LocalDateTime updatedAt;

    @Builder
    public Inventory(String productId, String productName, Integer quantity) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.reservedQuantity = 0;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 재고 예약 (차감)
     */
    public boolean reserve(int amount) {
        if (getAvailableQuantity() < amount) {
            return false;
        }
        this.reservedQuantity += amount;
        this.updatedAt = LocalDateTime.now();
        return true;
    }

    /**
     * 재고 확정 (예약된 수량을 실제로 차감)
     */
    public void confirm(int amount) {
        this.quantity -= amount;
        this.reservedQuantity -= amount;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 보상 트랜잭션: 예약 취소 (재고 복구)
     */
    public void cancelReservation(int amount) {
        this.reservedQuantity -= amount;
        this.updatedAt = LocalDateTime.now();
    }

    public int getAvailableQuantity() {
        return this.quantity - this.reservedQuantity;
    }
}