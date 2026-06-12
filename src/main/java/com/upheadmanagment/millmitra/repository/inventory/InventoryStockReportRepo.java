/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.InventoryStockReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InventoryStockReportRepo extends JpaRepository<InventoryStockReport, Long> {
    Optional<InventoryStockReport> findByInventoryIdAndCreatedAtBetweenAndDeletedFalse(Long inventory_id, LocalDateTime fromDate, LocalDateTime toDate);

    @Query(value = "SELECT * FROM inventory_stock_report i WHERE i.mill_id = :millId AND i.inventory_id=:inventoryId AND i.created_at BETWEEN :createdAtAfter and :createdAtBefore AND i.deleted = false", nativeQuery = true)
    Optional<InventoryStockReport> findByInventoryAndMillIdAndCreatedAtBetweenAndDeletedFalse(
            @Param("inventoryId") Long inventoryId,
            @Param("millId") Long millId,
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore);

    @Query(value = "SELECT * FROM inventory_stock_report i WHERE i.mill_id = :millId AND i.inventory_id=:inventoryId AND i.deleted = false ORDER BY i.created_at desc limit 1", nativeQuery = true)
    Optional<InventoryStockReport> findLastInventoryStock(@Param("inventoryId") Long inventoryId, @Param("millId") Long millId);

    @Query(value = "SELECT * FROM inventory_stock_report i WHERE i.mill_id = :millId AND i.inventory_id = :inventoryId AND i.deleted = false AND i.created_at < :before ORDER BY i.created_at DESC LIMIT 1", nativeQuery = true)
    Optional<InventoryStockReport> findLastInventoryStockBefore(
            @Param("inventoryId") Long inventoryId,
            @Param("millId") Long millId,
            @Param("before") LocalDateTime before);

    List<InventoryStockReport> findAllByMillIdInAndDeletedFalseAndCreatedAtBetween(
            List<Long> millIds,
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore
    );

    List<InventoryStockReport> findAllByDeletedFalseAndCreatedAtBetweenAndInventory_StockKeepingUnit(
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
    List<InventoryStockReport> findAllByMillIdsAndDeletedFalseAndCreatedAtBetweenAndStockKeepingUnit(
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore,
            @Param("stockKeepingUnit") String stockKeepingUnit,
            @Param("millIds") List<Long> millIds
    );

    @Query(value = "SELECT * FROM inventory_stock_report i " +
            "WHERE i.mill_id IN (:millIds) " +
            "AND i.deleted = false " +
            "AND i.created_at BETWEEN :createdAtAfter AND :createdAtBefore", nativeQuery = true)
    List<InventoryStockReport> findAllByMillIdsAndDeletedFalseAndCreatedAtBetween(
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore,
            @Param("millIds") List<Long> millIds
    );

    List<InventoryStockReport> findAllByDeletedFalseAndCreatedAtBetween(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    @Query(value = "SELECT * FROM inventory_stock_report i " +
            "WHERE i.inventory_id = :inventoryId " +
            "AND i.mill_id = :millId " +
            "AND i.deleted = false " +
            "AND i.created_at > :after " +
            "ORDER BY i.created_at ASC", nativeQuery = true)
    List<InventoryStockReport> findAllByInventoryIdAndMillIdAndDeletedFalseAndCreatedAtAfterOrderByCreatedAtAsc(
            @Param("inventoryId") Long inventoryId,
            @Param("millId") Long millId,
            @Param("after") LocalDateTime after
    );

    @Modifying
    @Query(value = "UPDATE inventory_stock_report SET created_at = :createdAt WHERE id = :id", nativeQuery = true)
    void updateCreatedAt(@Param("id") Long id, @Param("createdAt") LocalDateTime createdAt);
}
