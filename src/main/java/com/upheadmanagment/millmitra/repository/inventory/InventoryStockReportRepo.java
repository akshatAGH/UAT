/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InventoryStockReportRepo extends JpaRepository<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport, Long> {
    Optional<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findByInventoryIdAndCreatedAtBetweenAndDeletedFalse(Long inventory_id, LocalDateTime fromDate, LocalDateTime toDate);

    @Query(value = "SELECT * FROM inventory_stock_report i WHERE i.mill_id = :millId AND i.inventory_id=:inventoryId AND i.created_at BETWEEN :createdAtAfter and :createdAtBefore AND i.deleted = false", nativeQuery = true)
    Optional<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findByInventoryAndMillIdAndCreatedAtBetweenAndDeletedFalse(
            @Param("inventoryId") Long inventoryId,
            @Param("millId") Long millId,
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore);

    @Query(value = "SELECT * FROM inventory_stock_report i WHERE i.mill_id = :millId AND i.inventory_id=:inventoryId AND i.deleted = false ORDER BY i.created_at desc limit 1", nativeQuery = true)
    Optional<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findLastInventoryStock(@Param("inventoryId") Long inventoryId, @Param("millId") Long millId);

    @Query(value = "SELECT * FROM inventory_stock_report i WHERE i.mill_id = :millId AND i.inventory_id = :inventoryId AND i.deleted = false AND i.created_at < :before ORDER BY i.created_at DESC LIMIT 1", nativeQuery = true)
    Optional<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findLastInventoryStockBefore(
            @Param("inventoryId") Long inventoryId,
            @Param("millId") Long millId,
            @Param("before") LocalDateTime before);

    List<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findAllByMillIdInAndDeletedFalseAndCreatedAtBetween(
            List<Long> millIds,
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore
    );

    List<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findAllByDeletedFalseAndCreatedAtBetweenAndInventory_StockKeepingUnit(
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore,
            String stockKeepingUnit
    );

    @Query(value = "SELECT i.* FROM inventory_stock_report i " +
            "JOIN inventory inv ON i.inventory_id = inv.id " +
            "WHERE i.mill_id IN (:millIds) " +
            "AND i.deleted = false " +
            "AND i.created_at BETWEEN :createdAtAfter AND :createdAtBefore " +
            "AND inv.stock_keeping_unit = :stockKeepingUnit", nativeQuery = true)
    List<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findAllByMillIdsAndDeletedFalseAndCreatedAtBetweenAndStockKeepingUnit(
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore,
            @Param("stockKeepingUnit") String stockKeepingUnit,
            @Param("millIds") List<Long> millIds
    );

    @Query(value = "SELECT * FROM inventory_stock_report i " +
            "WHERE i.mill_id IN (:millIds) " +
            "AND i.deleted = false " +
            "AND i.created_at BETWEEN :createdAtAfter AND :createdAtBefore", nativeQuery = true)
    List<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findAllByMillIdsAndDeletedFalseAndCreatedAtBetween(
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore,
            @Param("millIds") List<Long> millIds
    );

    List<com.upheadmanagment.millmitra.entity.inward.InventoryStockReport> findAllByDeletedFalseAndCreatedAtBetween(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);
}
