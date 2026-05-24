/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.Inventory;
import com.upheadmanagment.millmitra.entity.inventory.InventoryRequest;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    @Query("SELECT DISTINCT i.requisitionID FROM InventoryRequest i")
    List<String> findAllDistinctRequisitionID();

    boolean existsByInventory(Inventory inventory);

    Optional<InventoryRequest> findByInventoryAndRequisitionID(Inventory inventory, String requisitionID);

    @Query("SELECT ir FROM InventoryRequest ir WHERE ir.id NOT in :ids AND ir.requisitionID = :requisitionID")
    List<InventoryRequest> findAllByRequisitionIDAndIdsNotIn(String requisitionID, List<Long> ids);

    List<InventoryRequest> findAllByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);

    @Query("SELECT ir FROM InventoryRequest ir " +
            "WHERE ir.deleted = false " +
            "AND ir.requestStatus IN :requestStatus " +
            "AND ((:search IS NOT NULL AND LOWER(ir.requisitionID) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "     OR (:search IS NULL AND ir.createdAt BETWEEN :startDate AND :endDate))")
    List<InventoryRequest> findAllByCreatedAtBetweenAndRequestStatusIn(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("requestStatus") List<InventoryEnums.ApprovalStatus> requestStatus,
            @Param("search") String search
    );

    @Query(value = "SELECT * FROM inventory_request ir " +
            "WHERE ir.request_status IN (:requestStatus) " +
            "AND ir.deleted = false " +
            "AND ((:search IS NOT NULL AND LOWER(ir.requisition_id) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "     OR (:search IS NULL AND ir.created_at BETWEEN :startDate AND :endDate)) " +
            "AND JSON_OVERLAPS(ir.associated_mill_ids, CAST(:millIds AS JSON))", nativeQuery = true)
    List<InventoryRequest> findAllByCreatedAtBetweenAndRequestStatusInWithMillIds(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("millIds") String millIds,
            @Param("requestStatus") List<String> requestStatus,
            @Param("search") String search
    );
    
    @Query("SELECT ir FROM InventoryRequest ir " +
            "WHERE ir.deleted = false " +
            "AND ir.requestStatus IN :requestStatus")
    List<InventoryRequest> findAllByRequestStatusIn(@Param("requestStatus") List<InventoryEnums.ApprovalStatus> requestStatus);

    @Modifying
    @Transactional
    @Query("UPDATE InventoryRequest ir SET ir.requestStatus = :requestStatus WHERE ir.requisitionID = :requisitionID")
    void updateRequestStatusByRequisitionID(@Param("requestStatus") InventoryEnums.ApprovalStatus requestStatus,
                                            @Param("requisitionID") String requisitionID);

    @Query("SELECT MAX(i.createdAt) FROM InventoryRequest i WHERE i.requisitionID = :requisitionID")
    LocalDateTime findLatestCreatedAtBasedOnRequisitionID(String requisitionID);
}
