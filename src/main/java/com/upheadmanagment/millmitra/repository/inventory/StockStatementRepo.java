/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.StockStatement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockStatementRepo extends JpaRepository<StockStatement, Long> {
    List<StockStatement> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime localDateTime, LocalDateTime localDateTime1);

    List<StockStatement> findAllByProductBagMappingIdAndDeletedFalseOrderByCreatedAtDesc(Long productBagMappingId);

    /**
     * Find stock statement by product and date range - may return multiple results
     * Use findAllByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse for safe handling
     */
    Optional<StockStatement> findByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(
            Long productBagMappingId,
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore
    );

    /**
     * Find all stock statements by product and date range - handles duplicates safely
     */
    List<StockStatement> findAllByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(
            Long productBagMappingId,
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore
    );

    /**
     * Find first (most recent) stock statement by product and date range - handles duplicates safely
     */
    Optional<StockStatement> findFirstByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDesc(
            Long productBagMappingId,
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore
    );

    Optional<StockStatement> findTop1ByProductBagMappingIdAndDeletedFalseAndCreatedAtLessThanEqualOrderByCreatedAtDesc(Long productBagMappingId, LocalDateTime createdAt);

    @Query("SELECT s FROM StockStatement s WHERE s.id IN (SELECT MAX(ss.id) FROM StockStatement ss GROUP BY ss.productBagMappingId)")
    List<StockStatement> findLatestStockStatementsForAllProducts();

    @Query("SELECT s FROM StockStatement s WHERE s.id IN (SELECT MAX(ss.id) FROM StockStatement ss WHERE ss.createdAt <= :date GROUP BY ss.productBagMappingId)")
    List<StockStatement> findLatestStockStatementsForAllProductsByDate(@Param("date") LocalDateTime date);

    @Query("SELECT s FROM StockStatement s WHERE s.productBagMappingId = :productBagMappingId AND s.id = (SELECT MAX(ss.id) FROM StockStatement ss WHERE ss.productBagMappingId = :productBagMappingId)")
    Optional<StockStatement> findLatestByProductBagMappingIdAndDeletedFalse(Long productBagMappingId);

    @Query(
            value = """
                    SELECT * FROM stock_statement s
                    WHERE s.created_at <= :createdAt
                      AND JSON_OVERLAPS(s.associated_mill_ids, CAST(:millIds AS JSON))
                      AND s.deleted = 'false'
                    """,
            nativeQuery = true
    )
    List<StockStatement> findAllSnapshotsBeforeAndMillIds(@Param("createdAt") LocalDateTime createdAt,
                                                           @Param("millIds") String millIds);
}


/*
SELECT *
FROM stock_statement
WHERE id IN (
    SELECT MAX(id)
    FROM stock_statement
    GROUP BY product_bag_mapping_id
);
 */