/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface RepackagingSourceStockStatementRepo extends JpaRepository<RepackagingSourceStockStatement, Long> {

    Optional<RepackagingSourceStockStatement> findFirstByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDesc(
            Long productBagMappingId,
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore
    );

    Optional<RepackagingSourceStockStatement> findFirstByOutsourceMainProductIdAndCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDesc(
            Long outsourceMainProductId,
            LocalDateTime createdAtAfter,
            LocalDateTime createdAtBefore
    );

    Optional<RepackagingSourceStockStatement> findFirstByProductBagMappingIdAndDeletedFalseOrderByCreatedAtDesc(Long productBagMappingId);

    Optional<RepackagingSourceStockStatement> findFirstByOutsourceMainProductIdAndDeletedFalseOrderByCreatedAtDesc(Long outsourceMainProductId);

    // Find the latest stock statement for a product/outsource that was created ON/BEFORE the provided date
    Optional<RepackagingSourceStockStatement> findFirstByProductBagMappingIdAndDeletedFalseAndCreatedAtLessThanEqualOrderByCreatedAtDesc(
            Long productBagMappingId,
            LocalDateTime createdAt
    );

    Optional<RepackagingSourceStockStatement> findFirstByOutsourceMainProductIdAndDeletedFalseAndCreatedAtLessThanEqualOrderByCreatedAtDesc(
            Long outsourceMainProductId,
            LocalDateTime createdAt
    );

    List<RepackagingSourceStockStatement> findAllByOutsourceMainProductIdAndDeletedFalseOrderByCreatedAtDesc(Long outsourceMainProductId);
}


