/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Inventory;
import com.upheadmanagment.millmitra.entity.InventoryRequest;
import com.upheadmanagment.millmitra.enums.InventoryEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRequestRepo extends JpaRepository<InventoryRequest, Long> {
    List<InventoryRequest> findAllByRequisitionID(String requisitionID);

    boolean existsByRequisitionID(String requisitionID);

    boolean existsByInventory(Inventory inventory);

    Optional<InventoryRequest> findByInventory(Inventory inventory);

    @Query("SELECT ir FROM InventoryRequest ir WHERE ir.id NOT in :ids AND ir.requisitionID = :requisitionID")
    List<InventoryRequest> findAllByRequisitionIDAndIdsNotIn(String requisitionID, List<Long> ids);

    List<InventoryRequest> findAllByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    @Query(value = "SELECT * FROM inventory_request ir " +
            "WHERE ir.status IN :statuses " +
            "AND ir.created_at BETWEEN :startDate AND :endDate",
            nativeQuery = true)
    List<InventoryRequest> findAllByCreatedAtBetweenAndStatusIn(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("statuses") List<InventoryEnums.ApprovalStatus> statuses
    );
}
