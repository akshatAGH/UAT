/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.sales;

import com.upheadmanagment.millmitra.entity.sauda.sales.DirectSaudaProduct;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface DirectSaudaProductRepo extends JpaRepository<DirectSaudaProduct, Long> {
    List<DirectSaudaProduct> findByPurchaseOrderInformationId(PurchaseOrderInformation purchaseOrderInformationId);

    List<DirectSaudaProduct> findByPurchaseOrderInformationIdAndDeletedFalse(PurchaseOrderInformation purchaseOrderInformationId);

    java.util.Optional<DirectSaudaProduct> findByIdAndPurchaseOrderInformationIdAndDeletedFalse(Long id, PurchaseOrderInformation purchaseOrderInformationId);

    java.util.Optional<DirectSaudaProduct> findFirstByPurchaseOrderInformationIdAndProductIdAndDeletedFalse(
            PurchaseOrderInformation purchaseOrderInformationId, Long productId);

    List<DirectSaudaProduct> findByPurchaseOrderInformationIdIn(Collection<PurchaseOrderInformation> purchaseOrderInformationIds);

    List<DirectSaudaProduct> findAllByPurchaseOrderInformationIdIdAndDeletedFalse(Long poId);
}
