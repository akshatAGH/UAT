/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inward.InventoryStockReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InventoryStockReportRepo extends JpaRepository<InventoryStockReport, Long> {
    Optional<InventoryStockReport> findByInventoryIdAndCreatedAtBetweenAndDeletedFalse(Long inventory_id, LocalDateTime fromDate, LocalDateTime toDate);

    @Query(value = "SELECT * FROM inventory_stock_report i WHERE  JSON_OVERLAPS(i.mill_ids, CAST(:millIds AS JSON)) AND i.inventory_id=:inventoryId AND i.created_at BETWEEN :createdAtAfter and :createdAtBefore", nativeQuery = true)
    Optional<InventoryStockReport> findByInventoryAndMillIdsContainsAndCreatedAtBetweenAndDeletedFalse(
            @Param("inventoryId") Long inventoryId,
            @Param("millIds") String millIds,
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore);

    @Query(value = "SELECT * FROM inventory_stock_report i WHERE  JSON_OVERLAPS(i.mill_ids, CAST(:millIds AS JSON)) AND i.inventory_id=:inventoryId ORDER BY i.created_at desc limit 1", nativeQuery = true)
    Optional<InventoryStockReport> findLastInventoryStock(@Param("inventoryId") Long inventoryId, @Param("millIds") String millIds);

    List<InventoryStockReport> findAllByDeletedFalseAndCreatedAtBetweenAndInventory_StockKeepingUnit(
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore,
            String stockKeepingUnit
    );

    @Query(value = "SELECT * FROM inventory_stock_report i " +
            "JOIN inventory inv ON i.inventory_id = inv.id " +
            "WHERE JSON_OVERLAPS(i.mill_ids, CAST(:millIds AS JSON)) " +
            "AND i.deleted = 'false' " +
            "AND i.created_at BETWEEN :createdAtAfter AND :createdAtBefore " +
            "AND inv.stock_keeping_unit = :stockKeepingUnit", nativeQuery = true)
    List<InventoryStockReport> findAllByMillIdsAndDeletedFalseAndCreatedAtBetweenAndStockKeepingUnit(
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore,
            @Param("stockKeepingUnit") String stockKeepingUnit,
            @Param("millIds") String millIds
    );

    List<InventoryStockReport> findAllByDeletedFalseAndCreatedAtBetween(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);
}
