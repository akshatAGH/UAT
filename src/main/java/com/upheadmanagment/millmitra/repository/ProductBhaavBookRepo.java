/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ProductBhaavBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductBhaavBookRepo extends JpaRepository<ProductBhaavBook, Long> {

    @Query(value = "SELECT * FROM product_bhaav_book b " +
            "WHERE JSON_CONTAINS(b.product_ids, CAST(:productId AS JSON)) " +
            "AND b.created_at BETWEEN :startDate AND :endDate AND b.active = true",
            nativeQuery = true)
    Optional<ProductBhaavBook> findByProductIdAndCreatedAtBetween(@Param("productId") Long productId,
                                                                  @Param("startDate") LocalDateTime startDate,
                                                                  @Param("endDate") LocalDateTime endDate);

    @Query(value = "SELECT * FROM product_bhaav_book b " +
            "WHERE JSON_OVERLAPS(b.product_ids, CAST(:productIds AS JSON)) " +
            "AND b.created_at BETWEEN :startDate AND :endDate AND b.active = true",
            nativeQuery = true)
    List<ProductBhaavBook> findAllByProductIdAndCreatedAtBetween(@Param("productIds") List<Long> productIds,
                                                                 @Param("startDate") LocalDateTime startDate,
                                                                 @Param("endDate") LocalDateTime endDate);

//    @Query(value = "SELECT * FROM bhaav_book b WHERE JSON_CONTAINS(b.mill_ids, CAST(:millId AS JSON))", nativeQuery = true)
//    List<ProductBhaavBook> findAllByMillId(@Param("millId") Long millId);
}
