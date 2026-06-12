/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.dispatch;

import com.upheadmanagment.millmitra.entity.dispatch.DispatchDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DispatchDeliveryRepo extends JpaRepository<DispatchDelivery, Long> {

    @Query(value = "SELECT * FROM dispatch_delivery dd " +
            "WHERE dd.created_at between :startDate and :endDate " +
            "AND JSON_OVERLAPS( dd.associated_mill_ids, cast(:millIds as JSON) ) " +
            "AND (dd.hidden = false OR dd.hidden IS NULL) " +
            "AND dd.deleted = 'false'",
            nativeQuery = true
    )
    List<DispatchDelivery> findAllByCreatedAtBetweenAndMillIdsInAndDeletedFalse(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("millIds") String millIds);

    @Query(value = "SELECT * FROM dispatch_delivery dd " +
            "WHERE JSON_OVERLAPS( dd.associated_mill_ids, cast(:millIds as JSON) ) " +
            "AND (dd.hidden = false OR dd.hidden IS NULL) " +
            "AND dd.deleted = 'false'",
            nativeQuery = true
    )
    List<DispatchDelivery> findAllByMillIds(@Param("millIds") String millIds);

    List<DispatchDelivery> findAllByProductSaudaResponseIdAndDeletedFalse(Long productSaudaResponseId);

    Optional<DispatchDelivery> findByIdAndDeletedFalse(Long id);

    List<DispatchDelivery> findAllByChallanIdAndDeletedFalse(Long challanId);

    Optional<DispatchDelivery> findTopByProductSaudaResponseIdAndDeletedFalseOrderByCreatedAtDescIdDesc(Long productSaudaResponseId);

    List<DispatchDelivery> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime from, LocalDateTime to);

    @Modifying
    @jakarta.transaction.Transactional
    @Query(value = "UPDATE dispatch_delivery SET hidden = :hidden WHERE product_sauda_response_id = :productSaudaResponseId", nativeQuery = true)
    void setHiddenByProductSaudaResponseId(@Param("productSaudaResponseId") Long productSaudaResponseId, @Param("hidden") boolean hidden);
}
