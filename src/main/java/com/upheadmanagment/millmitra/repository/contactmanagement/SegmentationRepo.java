/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.contactmanagement;

import com.upheadmanagment.millmitra.entity.contactmanagement.Segmentation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SegmentationRepo extends JpaRepository<Segmentation, Long> {
    //    For Purchase Part
    List<Segmentation> findAllByFavoriteAndPartyIdAndPurchaseSupplierTrueAndDeletedFalse(boolean favorite, boolean partyId);

    List<Segmentation> findAllByPartyIdAndPurchaseSupplierTrueAndDeletedFalse(boolean partyId);

    List<Segmentation> findAllByFavoriteAndBrokerIdAndPurchaseSupplierTrueAndDeletedFalse(boolean favorite, boolean brokerId);

    List<Segmentation> findAllByBrokerIdAndPurchaseSupplierTrueAndDeletedFalse(boolean brokerId);

    @Query("SELECT b FROM Segmentation b WHERE b.purchaseSupplier = true")
    Page<Segmentation> findAllAndPurchaseSupplierTrue(Pageable pageable);

    @Query("SELECT b FROM Segmentation b WHERE b.purchaseSupplier = true AND b.deleted = false AND LOWER(b.groupName) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Segmentation> searchAllByPurchaseSupplierTrue(@Param("search") String search, Pageable pageable);

    @Query("SELECT b FROM Segmentation b WHERE b.purchaseSupplier = true AND b.deleted = false AND LOWER(b.groupName) LIKE LOWER(CONCAT('%', :search, '%'))")
    List<Segmentation> searchAllByPurchaseSupplierTrueList(@Param("search") String search);

    @Query("SELECT b FROM Segmentation b WHERE b.id IN :ids AND b.purchaseSupplier = true AND b.deleted = false")
    List<Segmentation> findAllByIdAndPurchaseSupplierTrue(@Param("ids") List<Long> ids);

    //    For Sales Part
    List<Segmentation> findAllByFavoriteAndCustomerIdAndSalesSupplierTrueAndDeletedFalse(boolean favorite, boolean customerId);

    List<Segmentation> findAllByFavoriteAndBrokerIdAndSalesSupplierTrueAndDeletedFalse(boolean favorite, boolean brokerId);

    List<Segmentation> findAllByBrokerIdAndSalesSupplierTrueAndDeletedFalse(boolean brokerId);

    List<Segmentation> findAllByCustomerIdAndSalesSupplierTrueAndDeletedFalse(boolean customerId);

    @Query("SELECT b FROM Segmentation b WHERE b.salesSupplier = true AND b.deleted = false")
    Page<Segmentation> findAllAndSalesSupplierTrue(Pageable pageable);

    @Query("SELECT b FROM Segmentation b WHERE b.salesSupplier = true AND b.deleted = false AND LOWER(b.groupName) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Segmentation> searchAllBySalesSupplierTrue(@Param("search") String search, Pageable pageable);

    @Query("SELECT b FROM Segmentation b WHERE b.salesSupplier = true AND b.deleted = false AND LOWER(b.groupName) LIKE LOWER(CONCAT('%', :search, '%'))")
    List<Segmentation> searchAllBySalesSupplierTrueList(@Param("search") String search);

    @Query("SELECT b FROM Segmentation b WHERE b.id IN :ids AND b.salesSupplier = true AND b.deleted = false")
    List<Segmentation> findAllByIdAndSalesSupplierTrue(@Param("ids") List<Long> ids);

    // Transporter Part
    List<Segmentation> findAllByTransporterIdTrue();

    Page<Segmentation> findAllByTransporterIdTrue(Pageable pageable);

    Optional<Segmentation> findByIdAndDeletedFalse(Long id);

    Page<Segmentation> findAllByPurchaseSupplierTrueAndDeletedFalse(Pageable pageable);
}
