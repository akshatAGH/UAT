/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.sales;

import com.upheadmanagment.millmitra.entity.sauda.sales.OpenSalesSauda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OpenSalesSaudaRepo extends JpaRepository<OpenSalesSauda, Long> {
    List<OpenSalesSauda> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<OpenSalesSauda> findAllByPurchaseOrderInformationIdInAndDeletedFalse(List<Long> purchaseOrderInformationIds);

    Optional<OpenSalesSauda> findByPurchaseOrderInformationIdAndDeletedFalse(Long purchaseOrderInformationId);

    Optional<OpenSalesSauda> findByPurchaseOrderInformationId(Long id);
}
