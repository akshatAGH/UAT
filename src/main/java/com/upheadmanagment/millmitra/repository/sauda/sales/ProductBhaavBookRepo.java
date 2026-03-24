/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.sales;

import com.upheadmanagment.millmitra.entity.sauda.sales.ProductBhaavBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductBhaavBookRepo extends JpaRepository<ProductBhaavBook, Long> {

    @Query(value = "SELECT * FROM product_bhaav_book b " +
            "WHERE JSON_CONTAINS(b.product_ids, CAST(:productId AS JSON)) " +
            "AND b.active = true AND b.deleted = 'false' AND b.created_at BETWEEN :startDate AND :endDate",
            nativeQuery = true)
    Optional<ProductBhaavBook> findByProductIdAndCreatedAtBetween(@Param("productId") Long productId,
                                                                  @Param("startDate") LocalDateTime startDate,
                                                                  @Param("endDate") LocalDateTime endDate);


    List<ProductBhaavBook> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime startDate, LocalDateTime endDate);

    @Query(value = """
            SELECT * FROM product_bhaav_book b
            WHERE b.created_at BETWEEN :startDate AND :endDate
              AND JSON_OVERLAPS(b.mill_ids, CAST(:millIds AS JSON))
              AND b.deleted = 'false'
            """, nativeQuery = true)
    List<ProductBhaavBook> findAllByCreatedAtBetweenAndMillIdsAndDeletedFalse(@Param("startDate") LocalDateTime startDate,
                                                                               @Param("endDate") LocalDateTime endDate,
                                                                               @Param("millIds") String millIds);

    @Query("SELECT p.id FROM ProductBhaavBook p " +
            "WHERE p.active = true AND p.deleted = false AND p.createdAt BETWEEN :startDate AND :endDate")
    List<Long> findAllIdsByCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);


    @Query(value = "SELECT b.product_ids " +
            "FROM product_bhaav_book b " +
            "WHERE b.created_at BETWEEN :startDate AND :endDate " +
            "AND JSON_OVERLAPS(b.mill_ids, CAST(:millIds AS JSON)) " +
            "AND b.deleted = 'false'", nativeQuery = true)
    List<String> findAllProductIdsByCreatedAtBetweenAndDeletedFalse(@Param("startDate") LocalDateTime startDate,
                                                                    @Param("endDate") LocalDateTime endDate,
                                                                    @Param("millIds") String millIds);


    Optional<ProductBhaavBook> findByIdAndDeletedFalse(Long id);

    Optional<ProductBhaavBook> findFirstByCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDesc(LocalDateTime startDate, LocalDateTime endDate);
}
