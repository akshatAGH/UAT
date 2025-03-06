/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.SmallPacking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SmallPackingRepo extends JpaRepository<SmallPacking, Long> {
    Optional<SmallPacking> findByProductAndTotalSmallPackingIdAndCreatedAtBetween(ProductBagMapping product, Long totalSmallPackingId, LocalDateTime createdAt, LocalDateTime createdAt2);

    @Query("SELECT sp FROM SmallPacking sp WHERE sp.totalSmallPackingId IN :totalSmallPackingIds")
    List<SmallPacking> findAllByTotalSmallPackingIds(@Param("totalSmallPackingIds") List<Long> totalSmallPackingIds);

    Optional<SmallPacking> findByIdAndDeletedFalse(Long id);
}
