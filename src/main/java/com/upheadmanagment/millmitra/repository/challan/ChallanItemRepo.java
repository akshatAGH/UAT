/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.challan;

import com.upheadmanagment.millmitra.entity.challan.ChallanItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChallanItemRepo extends JpaRepository<ChallanItem, Long> {
    List<ChallanItem> findByDeliveryChallanId(Long deliveryChallanId);

    List<ChallanItem> findByDeliveryChallanIdAndDeletedFalse(Long deliveryChallanId);

    java.util.Optional<ChallanItem> findByIdAndDeliveryChallanIdAndDeletedFalse(Long id, Long deliveryChallanId);

    /**
     * Returns all ChallanItems belonging to non-deleted, non-cancelled Delivery Challans
     * whose {@code saudaId} matches the given {@link com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation} ID.
     * Used by {@code ProductSaudaService.subTrackDeliveredQuantity} to deduct
     * challan-dispatched quantities from the pending sauda response.
     */
    @Query("""
            SELECT ci FROM ChallanItem ci
            WHERE ci.deliveryChallan.saudaId = :saudaId
              AND ci.deliveryChallan.deleted = false
              AND ci.deleted = false
              AND ci.deliveryChallan.status != 'CANCELLED'
            """)
    List<ChallanItem> findAllByChallanSaudaId(@Param("saudaId") Long saudaId);
}
