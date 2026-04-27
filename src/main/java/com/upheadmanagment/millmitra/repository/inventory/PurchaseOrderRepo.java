/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.PurchaseOrder;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepo extends JpaRepository<PurchaseOrder, Long> {

    Optional<PurchaseOrder> findByIdAndDeletedFalse(Long id);

    boolean existsByInvoiceNumberAndDeletedFalse(String invoiceNumber);

    boolean existsByInvoiceNumberAndIdNotAndDeletedFalse(String invoiceNumber, Long id);

    List<PurchaseOrder> findAllByDeletedFalse();

    Page<PurchaseOrder> findAllByDeletedFalse(Pageable pageable);

    List<PurchaseOrder> findAllByRequisitionIdAndDeletedFalse(String requisitionId);

    List<PurchaseOrder> findAllByStatusAndDeletedFalse(InventoryEnums.PurchaseOrderStatus status);

    List<PurchaseOrder> findAllBySupplierIdAndDeletedFalse(Long supplierId);

    List<PurchaseOrder> findAllByOrderDateBetweenAndDeletedFalse(LocalDate from, LocalDate to);

    @Query("SELECT po FROM PurchaseOrder po WHERE po.deleted = false " +
            "AND (:search IS NULL OR (" +
            "    LOWER(po.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.poNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.requisitionId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :search, '%')))) " +
            "AND (:date IS NULL OR po.orderDate = :date) " +
            "AND (:fromDate IS NULL OR po.orderDate >= :fromDate) " +
            "AND (:toDate IS NULL OR po.orderDate <= :toDate) " +
            "AND (:status IS NULL OR po.status = :status) " +
            "ORDER BY po.createdAt DESC")
    List<PurchaseOrder> filterAllByDeletedFalse(
            @Param("search") String search,
            @Param("date") LocalDate date,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("status") InventoryEnums.PurchaseOrderStatus status);

    @Query(value = "SELECT po FROM PurchaseOrder po WHERE po.deleted = false " +
            "AND (:search IS NULL OR (" +
            "    LOWER(po.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.poNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.requisitionId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :search, '%')))) " +
            "AND (:date IS NULL OR po.orderDate = :date) " +
            "AND (:fromDate IS NULL OR po.orderDate >= :fromDate) " +
            "AND (:toDate IS NULL OR po.orderDate <= :toDate) " +
            "AND (:status IS NULL OR po.status = :status)",
            countQuery = "SELECT COUNT(po) FROM PurchaseOrder po WHERE po.deleted = false " +
            "AND (:search IS NULL OR (" +
            "    LOWER(po.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.poNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.requisitionId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "    LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :search, '%')))) " +
            "AND (:date IS NULL OR po.orderDate = :date) " +
            "AND (:fromDate IS NULL OR po.orderDate >= :fromDate) " +
            "AND (:toDate IS NULL OR po.orderDate <= :toDate) " +
            "AND (:status IS NULL OR po.status = :status)")
    Page<PurchaseOrder> filterAllByDeletedFalse(
            @Param("search") String search,
            @Param("date") LocalDate date,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("status") InventoryEnums.PurchaseOrderStatus status,
            Pageable pageable);
}

