/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.AdditionalExpenses;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AdditionalExpensesRepo extends JpaRepository<AdditionalExpenses, Long> {

    Optional<AdditionalExpenses> findByProductIdAndRegionIdAndDeletedFalse(Long productId, Long regionId);

    boolean existsByProductIdAndRegionIdAndDeletedFalse(Long productId, Long regionId);

    Optional<AdditionalExpenses> findByIdAndDeletedFalse(Long id);

    List<AdditionalExpenses> findAllByDeletedFalse();

    @Query("SELECT MAX(a.updatedAt) FROM AdditionalExpenses a")
    LocalDateTime findLastUpdateTime();

    List<AdditionalExpenses> findAllByRegionIdAndDeletedFalse(Long regionId);

    Optional<AdditionalExpenses> findByProductIdAndRegionId(Long productId, Long regionId);
}
