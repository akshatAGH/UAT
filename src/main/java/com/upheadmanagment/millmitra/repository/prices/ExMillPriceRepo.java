/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ExMillPriceRepo extends JpaRepository<ExMillPrice, Long> {
    List<ExMillPrice> findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(Long productBagMappingId, List<Long> millId);

    Optional<ExMillPrice> findAllByProductBagMappingIdAndMillIdAndDeletedFalse(Long productBagMappingId, Long millId);

    List<ExMillPrice> findAllByMillIdInAndDeletedFalse(List<Long> millId);

    List<ExMillPrice> findAllByDeletedFalse();

    @Query("SELECT MAX(a.updatedAt) FROM ExMillPrice a")
    LocalDateTime findLastUpdateTime();

    Optional<ExMillPrice> findByIdAndDeletedFalse(Long id);

    @Query("""
            SELECT e FROM ExMillPrice e
            WHERE e.millId = :millId AND e.extraction IS NOT NULL AND e.deleted = false AND
            ((:chakki = true AND e.productBagMappingId IN
                (SELECT pbm.id FROM ProductBagMapping pbm
                 WHERE pbm.chakkiProduct = true AND pbm.deleted = false)
            ) OR
            (:chakki = false AND e.productBagMappingId IN
                (SELECT pbm.id FROM ProductBagMapping pbm
                 WHERE pbm.chakkiProduct = false AND pbm.deleted = false)
            ))
            """)
    List<ExMillPrice> findAllByChakkiProductPrice(
            @Param("millId") Long millId,
            @Param("chakki") boolean chakki);
}
