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
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;

@Repository
public interface SegmentationRepo extends JpaRepository<Segmentation, Long> {
    //    For Purchase Part
    List<Segmentation> findAllByFavoriteAndPartyIdAndPurchaseSupplierTrue(boolean favorite, boolean partyId);

    List<Segmentation> findAllByPartyIdAndPurchaseSupplierTrue(boolean partyId);

    List<Segmentation> findAllByFavoriteAndBrokerIdAndPurchaseSupplierTrue(boolean favorite, boolean brokerId);

    List<Segmentation> findAllByBrokerIdAndPurchaseSupplierTrue(boolean brokerId);

    List<Segmentation> findAllByIdAndPurchaseSupplierTrue(Iterable<Long> ids);

    //    For Sales Part
    List<Segmentation> findAllByFavoriteAndPartyIdAndSalesSupplierTrue(boolean favorite, boolean partyId);

    List<Segmentation> findAllByPartyIdAndSalesSupplierTrue(boolean partyId);

    List<Segmentation> findAllByFavoriteAndBrokerIdAndSalesSupplierTrue(boolean favorite, boolean brokerId);

    List<Segmentation> findAllByBrokerIdAndSalesSupplierTrue(boolean brokerId);

    List<Segmentation> findAllByIdAndSalesSupplierTrue(Iterable<Long> ids);

    Page<Segmentation> findAllAndSaleSupplierTrue(Pageable pageable);
}
