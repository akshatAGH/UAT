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

    /**
     * Find all price charts by millId (via PriceChartItem -> ExMillPrice).
     */
    @Query("SELECT DISTINCT pc FROM PriceChart pc " +
            "LEFT JOIN PriceChartItem pci ON (pci.priceChart = pc OR pci.priceChartBranded = pc) " +
            "LEFT JOIN ExMillPrice emp ON pci.exMillPriceId = emp.id " +
            "WHERE pc.deleted = false AND emp.millId = :millId " +
            "ORDER BY pc.chartDate DESC")
    List<PriceChart> findAllByMillIdAndDeletedFalseOrderByChartDateDesc(Long millId);

    /**
     * Find price charts by chart date and millId.
     */
    @Query("SELECT DISTINCT pc FROM PriceChart pc " +
            "LEFT JOIN PriceChartItem pci ON (pci.priceChart = pc OR pci.priceChartBranded = pc) " +
            "LEFT JOIN ExMillPrice emp ON pci.exMillPriceId = emp.id " +
            "WHERE pc.deleted = false AND pc.chartDate = :chartDate AND emp.millId = :millId")
    List<PriceChart> findAllByChartDateAndMillIdAndDeletedFalse(LocalDate chartDate, Long millId);

    /**
     * Find price charts between date range and millId.
     */
    @Query("SELECT DISTINCT pc FROM PriceChart pc " +
            "LEFT JOIN PriceChartItem pci ON (pci.priceChart = pc OR pci.priceChartBranded = pc) " +
            "LEFT JOIN ExMillPrice emp ON pci.exMillPriceId = emp.id " +
            "WHERE pc.deleted = false AND pc.chartDate BETWEEN :startDate AND :endDate AND emp.millId = :millId")
    List<PriceChart> findAllByChartDateBetweenAndMillIdAndDeletedFalse(LocalDate startDate, LocalDate endDate, Long millId);
}

