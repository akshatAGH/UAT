/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.PriceChart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PriceChartRepo extends JpaRepository<PriceChart, Long> {

    // Soft-delete aware methods to match project conventions
    List<PriceChart> findAllByDeletedFalse();

    Optional<PriceChart> findByIdAndDeletedFalse(Long id);

    boolean existsByIdAndDeletedFalse(Long id);

    /**
     * Find price charts by chart date.
     */
    List<PriceChart> findAllByChartDateAndDeletedFalse(LocalDate chartDate);

    /**
     * Find price charts between date range.
     */
    List<PriceChart> findAllByChartDateBetweenAndDeletedFalse(LocalDate startDate, LocalDate endDate);

    /**
     * Check if a price chart exists for a specific date.
     */
    boolean existsByChartDateAndDeletedFalse(LocalDate chartDate);

    /**
     * Get the last update time for price charts.
     */
    @Query("SELECT MAX(p.updatedAt) FROM PriceChart p")
    LocalDateTime findLastUpdateTime();

    /**
     * Find all price charts ordered by chart date descending.
     */
    List<PriceChart> findAllByDeletedFalseOrderByChartDateDesc();
}

