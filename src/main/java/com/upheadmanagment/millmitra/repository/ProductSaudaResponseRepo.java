/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductSaudaResponseRepo extends JpaRepository<ProductSaudaResponse, Long> {
    List<ProductSaudaResponse> findAllByProductBhaavBookId(Long productBhaavBookId);

    @Query("SELECT b FROM ProductSaudaResponse b " +
            "WHERE b.productBhaavBookId IN :productBhaavBookIds AND b.deleted = false")
    List<ProductSaudaResponse> findAllByProductBhaavBookIds(@Param("productBhaavBookIds") List<Long> productBhaavBookIds);

    @Query("SELECT b FROM ProductSaudaResponse b " +
            "WHERE b.productBhaavBookId IS NULL AND b.deleted = false AND b.createdAt BETWEEN :startDate AND :endDate")
    List<ProductSaudaResponse> findAllDirectSauda(@Param("startDate") LocalDateTime startDate,
                                                  @Param("endDate") LocalDateTime endDate);

    @Query("SELECT b FROM ProductSaudaResponse b " +
            "WHERE b.officerStatus IN :officerStatusList AND b.deleted = false AND b.createdAt BETWEEN :startDate AND :endDate")
    List<ProductSaudaResponse> findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List<ProductResponse> officerStatusList, @Param("startDate") LocalDateTime startDate,
                                                                                        @Param("endDate") LocalDateTime endDate);

    List<ProductSaudaResponse> findAllByNegotiationProcessTrueAndCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                                                                  @Param("endDate") LocalDateTime endDate);

    Optional<ProductSaudaResponse> findByProductBhaavBookIdAndBrokerIdAndProductId(Long productBhaavBookId, Long brokerId, Long productId);

    Optional<ProductSaudaResponse> findByProductBhaavBookIdAndCustomerIdAndProductId(Long productBhaavBookId, Long customerId, Long productId);

    List<ProductSaudaResponse> findAllByBrokerIdAndOfficerStatus(Long brokerId, ProductResponse officerStatus);

    List<ProductSaudaResponse> findAllByCustomerIdAndOfficerStatus(Long customerId, ProductResponse officerStatus);

    @Query("SELECT b.productSaudaId FROM ProductSaudaResponse b " +
            "WHERE b.productSaudaId IS NOT NULL")
    List<String> findAllSaudaIdsWhichAreNotNull();


    List<ProductSaudaResponse> findAllByOfficerStatus(ProductResponse productResponse);

    List<ProductSaudaResponse> findAllByBrokerId(Long id);

    List<ProductSaudaResponse> findAllByCustomerId(Long id);
}
