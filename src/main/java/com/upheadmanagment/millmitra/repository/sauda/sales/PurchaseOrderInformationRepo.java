/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.sales;

import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderInformationRepo extends JpaRepository<PurchaseOrderInformation, Long> {
    Optional<PurchaseOrderInformation> findByProductSaudaResponseId(Long productSaudaResponseId);

    @Query("SELECT p.purchaseOrderNumber FROM PurchaseOrderInformation p WHERE p.purchaseOrderNumber IS NOT NULL AND p.deleted = false")
    List<String> findAllPoNumbersWhichAreNotNull();

    Optional<PurchaseOrderInformation> findByIdAndDeletedFalse(Long id);

    List<PurchaseOrderInformation> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime from, LocalDateTime to);

    List<PurchaseOrderInformation> findAllByProductSaudaResponseIdInAndDeletedFalse(Collection<Long> productSaudaResponseIds);

    @Query(
            value = """
                    SELECT * FROM purchase_order_information 
                    WHERE created_at BETWEEN :from AND :to 
                    AND deleted = 'false'
                    AND (hidden = false OR hidden IS NULL)
                    AND JSON_OVERLAPS(associated_mill_ids, CAST(:associatedMillIds AS JSON))
                    """,
            nativeQuery = true
    )
    List<PurchaseOrderInformation> findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("associatedMillIds") String associatedMillIdsJson
    );

    @Query(
            value = """
                    SELECT poi.* FROM purchase_order_information poi
                    LEFT JOIN broker b ON b.id = poi.broker_id
                    LEFT JOIN customer c ON c.id = poi.customer_id
                    LEFT JOIN product_sauda_response psr ON psr.id = poi.product_sauda_response_id
                    WHERE poi.deleted = 'false'
                    AND (:includeHidden = true OR poi.hidden = false OR poi.hidden IS NULL)
                    AND (:from IS NULL OR :to IS NULL OR poi.created_at BETWEEN :from AND :to)
                    AND (
                        :search IS NULL
                        OR b.name LIKE CONCAT('%', :search, '%')
                        OR c.name LIKE CONCAT('%', :search, '%')
                        OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                    )
                    AND (
                        :millIdsJson IS NULL
                        OR JSON_OVERLAPS(poi.associated_mill_ids, CAST(:millIdsJson AS JSON))
                    )
                    """,
            nativeQuery = true
    )
    List<PurchaseOrderInformation> findAllByCreatedAtBetweenAndDeletedFalseWithSearch(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("search") String search,
            @Param("includeHidden") boolean includeHidden,
            @Param("millIdsJson") String millIdsJson
    );

    @Query(value = "SELECT * FROM purchase_order_information WHERE product_sauda_response_id = :productSaudaResponseId AND deleted = false", nativeQuery = true)
    Optional<PurchaseOrderInformation> findByProductSaudaResponseIdIgnoreHidden(@Param("productSaudaResponseId") Long productSaudaResponseId);

    @Modifying
    @jakarta.transaction.Transactional
    @Query(value = "UPDATE purchase_order_information SET hidden = :hidden WHERE product_sauda_response_id = :productSaudaResponseId", nativeQuery = true)
    void setHiddenByProductSaudaResponseId(@Param("productSaudaResponseId") Long productSaudaResponseId, @Param("hidden") boolean hidden);

}
