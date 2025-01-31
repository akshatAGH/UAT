/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Segmentation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SegmentationRepo extends JpaRepository<Segmentation, Long> {
    //    For Purchase Part
    List<Segmentation> findAllByFavoriteAndPartyIdAndPurchaseSupplierTrue(boolean favorite, boolean partyId);

    List<Segmentation> findAllByPartyIdAndPurchaseSupplierTrue(boolean partyId);

    List<Segmentation> findAllByFavoriteAndBrokerIdAndPurchaseSupplierTrue(boolean favorite, boolean brokerId);

    List<Segmentation> findAllByBrokerIdAndPurchaseSupplierTrue(boolean brokerId);

    @Query("SELECT b FROM Segmentation b WHERE b.purchaseSupplier = true")
    Page<Segmentation> findAllAndPurchaseSupplierTrue(Pageable pageable);

    @Query("SELECT b FROM Segmentation b WHERE b.id IN :ids AND b.purchaseSupplier = true")
    List<Segmentation> findAllByIdAndPurchaseSupplierTrue(@Param("ids") List<Long> ids);

    //    For Sales Part
    List<Segmentation> findAllByFavoriteAndCustomerIdAndSalesSupplierTrue(boolean favorite, boolean customerId);

    List<Segmentation> findAllByFavoriteAndBrokerIdAndSalesSupplierTrue(boolean favorite, boolean brokerId);

    List<Segmentation> findAllByBrokerIdAndSalesSupplierTrue(boolean brokerId);

    List<Segmentation> findAllByCustomerIdAndSalesSupplierTrue(boolean customerId);

    @Query("SELECT b FROM Segmentation b WHERE b.salesSupplier = true")
    Page<Segmentation> findAllAndSalesSupplierTrue(Pageable pageable);
    @Query("SELECT b FROM Segmentation b WHERE b.id IN :ids AND b.salesSupplier = true")
    List<Segmentation> findAllByIdAndSalesSupplierTrue(@Param("ids") List<Long> ids);

    // Transporter Part
    List<Segmentation> findAllByTransporterIdTrue();
    Page<Segmentation> findAllByTransporterIdTrue(Pageable pageable);
}
