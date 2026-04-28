/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.PurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseOrderItemRepo extends JpaRepository<PurchaseOrderItem, Long> {

    List<PurchaseOrderItem> findAllByPurchaseOrderIdAndDeletedFalse(Long purchaseOrderId);

    void deleteAllByPurchaseOrderId(Long purchaseOrderId);

    /**
     * Returns the most recent {@link PurchaseOrderItem} for every distinct inventory item.
     * "Most recent" is determined by the parent PurchaseOrder's {@code orderDate} (latest first).
     * When two PO lines share the same {@code orderDate} for the same inventory item, the one with
     * the higher {@code PurchaseOrderItem.id} (i.e. created last) is preferred.
     *
     * <p>Only non-deleted items whose parent PO is also non-deleted are considered.</p>
     */
    @Query("""
            SELECT poi
            FROM PurchaseOrderItem poi
            WHERE poi.deleted = false
              AND poi.purchaseOrder.deleted = false
              AND poi.purchaseOrder.orderDate = (
                  SELECT MAX(poi2.purchaseOrder.orderDate)
                  FROM PurchaseOrderItem poi2
                  WHERE poi2.deleted = false
                    AND poi2.purchaseOrder.deleted = false
                    AND poi2.inventory.id = poi.inventory.id
              )
              AND poi.id = (
                  SELECT MAX(poi3.id)
                  FROM PurchaseOrderItem poi3
                  WHERE poi3.deleted = false
                    AND poi3.purchaseOrder.deleted = false
                    AND poi3.inventory.id = poi.inventory.id
                    AND poi3.purchaseOrder.orderDate = poi.purchaseOrder.orderDate
              )
            ORDER BY poi.inventory.id ASC
            """)
    List<PurchaseOrderItem> findLatestItemPerInventory();
}

