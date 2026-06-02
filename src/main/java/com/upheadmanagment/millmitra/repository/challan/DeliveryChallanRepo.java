/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.challan;

import com.upheadmanagment.millmitra.entity.challan.DeliveryChallan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryChallanRepo extends JpaRepository<DeliveryChallan, Long> {
    Optional<DeliveryChallan> findByChallanNumber(String challanNumber);

    Collection<DeliveryChallan> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<DeliveryChallan> findAllBySaudaIdAndChallanDateBetweenAndDeletedFalse(Long saudaId, LocalDateTime from, LocalDateTime to);

    List<DeliveryChallan> findAllBySaudaIdAndDeletedFalse(Long saudaId);

    @Query("SELECT COALESCE(SUM(c.totalQuantity), 0) FROM DeliveryChallan c WHERE c.saudaId = :saudaId AND c.deleted = false AND c.status != 'CANCELLED'")
    BigDecimal sumTotalQuantityBySaudaId(@Param("saudaId") Long saudaId);

    @Query("""
            SELECT c FROM DeliveryChallan c
            WHERE c.deleted = false
              AND c.createdAt BETWEEN :from AND :to
              AND (
                    LOWER(c.challanNumber) LIKE LOWER(CONCAT('%', :query, '%'))
                    OR LOWER(c.saudaNumber) LIKE LOWER(CONCAT('%', :query, '%'))
                  )
            """)
    List<DeliveryChallan> searchByQueryAndDateRange(
            @Param("query") String query,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /**
     * Unified search query supporting optional date range, optional saudaId filter, and optional text search.
     * Passing {@code null} for any parameter disables that filter.
     */
    @Query(value = """
        SELECT c.* FROM delivery_challan c
        WHERE c.deleted = false
          AND (:excludePushed = false OR c.status != 'DISPATCHED')
          AND (:from IS NULL OR c.created_at >= :from)
          AND (:to IS NULL OR c.created_at <= :to)
          AND (:poId IS NULL OR c.sauda_id = :poId)
          AND (
                :saudaNumber IS NULL
                OR LOWER(c.sauda_number) LIKE LOWER(CONCAT('%', :saudaNumber, '%'))
              )
          AND (
                :query IS NULL
                OR LOWER(c.challan_number) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(c.sauda_number) LIKE LOWER(CONCAT('%', :query, '%'))
              )
          AND (:millIds IS NULL OR JSON_OVERLAPS(c.associated_mill_ids, cast(:millIds as JSON)))
        ORDER BY c.created_at DESC, c.id DESC
        """, nativeQuery = true)
    List<DeliveryChallan> searchWithFilters(
            @Param("query") String query,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("saudaNumber") String saudaNumber,
            @Param("poId") Long poId,
            @Param("excludePushed") boolean excludePushed,
            @Param("millIds") String millIds
    );
}
