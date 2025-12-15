package com.example.saga.saga.orchestration.steps;

import com.example.saga.domain.inventory.InventoryService;
import com.example.saga.saga.orchestration.OrderSagaContext;
import com.example.saga.saga.orchestration.SagaStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Step 3: 재고 예약
 *
 * 보상 트랜잭션: 재고 예약 취소
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReserveInventoryStep implements SagaStep<OrderSagaContext> {

    private final InventoryService inventoryService;

    @Override
    public void execute(OrderSagaContext context) {
        log.info("========== [Step 3] 재고 예약 시작 ==========");

        inventoryService.reserveInventory(context.getProductId(), context.getQuantity());
        context.setInventoryReserved(true);

        log.info("========== [Step 3] 재고 예약 완료 ==========");
    }

    @Override
    public void compensate(OrderSagaContext context) {
        if (!context.isInventoryReserved()) {
            log.info("[Step 3 보상] 재고가 예약되지 않아 보상 트랜잭션 스킵");
            return;
        }

        log.info("========== [Step 3 보상] 재고 예약 취소 시작: productId={} ==========", context.getProductId());
        inventoryService.cancelReservation(context.getProductId(), context.getQuantity());
        log.info("========== [Step 3 보상] 재고 예약 취소 완료 ==========");
    }

    @Override
    public String getName() {
        return "ReserveInventoryStep";
    }
}