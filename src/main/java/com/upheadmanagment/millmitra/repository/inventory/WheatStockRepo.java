/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.WheatStockEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface WheatStockRepo extends JpaRepository<WheatStockEntity, Long> {
        Optional<WheatStockEntity> findByCreatedAtBetween(LocalDateTime localDateTime, LocalDateTime now);

        List<WheatStockEntity> findAllByOrderByCreatedAtDesc();

        @Query(value = "SELECT * FROM wheat_stock_entity i WHERE  JSON_OVERLAPS(i.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND i.deleted = 'false' ORDER BY i.created_at DESC", nativeQuery = true)
        List<WheatStockEntity> findAllByOrderByCreatedAtDescAndMillIdIn(
                        @Param("associatedMillIds") String associatedMillIds);

        List<WheatStockEntity> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime fromDate, LocalDateTime toDate);

        /**
         * Returns all non-deleted records whose createdAt is strictly after
         * {@code after},
         * ordered oldest-first. Used for cascading opening-balance recalculation.
         */
        List<WheatStockEntity> findAllByCreatedAtAfterAndDeletedFalseOrderByCreatedAtAsc(LocalDateTime after);

        /**
         * Finds the most-recent WheatStockEntity whose createdAt is strictly before the
         * given date.
         * Used to determine the opening balance of a new period (e.g., start of a
         * month).
         */
        @Query(value = "SELECT * FROM wheat_stock_entity WHERE created_at < :date AND deleted = 'false' ORDER BY created_at DESC LIMIT 1", nativeQuery = true)
        Optional<WheatStockEntity> findLatestBeforeDate(@Param("date") LocalDateTime date);

        @Query(value = "SELECT * FROM wheat_stock_entity i WHERE JSON_OVERLAPS(i.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND i.created_at < :date AND i.deleted = 'false' ORDER BY i.created_at DESC LIMIT 1", nativeQuery = true)
        Optional<WheatStockEntity> findLatestBeforeDateAndMillIdIn(
                        @Param("date") LocalDateTime date,
                        @Param("associatedMillIds") String associatedMillIds);

        @Query(value = "SELECT * FROM wheat_stock_entity i WHERE  JSON_OVERLAPS(i.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND i.created_at BETWEEN :createdAtAfter AND :createdAtBefore AND i.deleted = 'false'", nativeQuery = true)
        List<WheatStockEntity> findAllByCreatedAtBetweenAndDeletedFalseAndMillIdIn(
                        @Param("createdAtAfter") LocalDateTime createdAtAfter,
                        @Param("createdAtBefore") LocalDateTime createdAtBefore,
                        @Param("associatedMillIds") String associatedMillIds);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query(value = "UPDATE wheat_stock_entity SET created_at = :createdAt WHERE id = :id", nativeQuery = true)
        void forceUpdateCreatedAt(@Param("id") Long id, @Param("createdAt") LocalDateTime createdAt);
}