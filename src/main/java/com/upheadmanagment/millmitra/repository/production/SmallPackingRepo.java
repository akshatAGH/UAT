/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.production.SmallPacking;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SmallPackingRepo extends JpaRepository<SmallPacking, Long> {
    Optional<SmallPacking> findByIdAndDeletedFalse(Long id);

    List<SmallPacking> findByProductOrderByCreatedAtDesc(ProductBagMapping product);

    Optional<SmallPacking> findByProductAndShiftIdAndDeletedFalse(ProductBagMapping product, String shiftId);

    List<SmallPacking> findAllByShiftIdAndDeletedFalse(String shiftId);

    @Query(
            value = """
                    SELECT * FROM small_packing sp
                    WHERE sp.created_at <= :createdAt
                      AND JSON_OVERLAPS(sp.associated_mill_ids, CAST(:millIds AS JSON))
                      AND sp.deleted = 'false'
                    """,
            nativeQuery = true
    )
    List<SmallPacking> findAllSnapshotsBeforeAndMillIds(@Param("createdAt") LocalDateTime createdAt,
                                                        @Param("millIds") String millIds);
}
