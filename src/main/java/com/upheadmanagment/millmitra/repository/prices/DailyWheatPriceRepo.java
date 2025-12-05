/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.DailyWheatPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyWheatPriceRepo extends JpaRepository<DailyWheatPrice, Long> {

    /**
     * Find wheat price for a specific date and mill.
     */
    Optional<DailyWheatPrice> findByPriceDateAndMillIdAndDeletedFalse(LocalDate priceDate, Long millId);

    /**
     * Find wheat price for a specific date (any mill).
     */
    Optional<DailyWheatPrice> findByPriceDateAndDeletedFalse(LocalDate priceDate);

    /**
     * Find all wheat prices for a specific mill.
     */
    List<DailyWheatPrice> findAllByMillIdAndDeletedFalseOrderByPriceDateDesc(Long millId);

    /**
     * Find all wheat prices.
     */
    List<DailyWheatPrice> findAllByDeletedFalseOrderByPriceDateDesc();

    /**
     * Find wheat prices between dates.
     */
    List<DailyWheatPrice> findAllByPriceDateBetweenAndDeletedFalseOrderByPriceDateDesc(
            LocalDate startDate, LocalDate endDate);

    /**
     * Find wheat prices between dates for a specific mill.
     */
    List<DailyWheatPrice> findAllByPriceDateBetweenAndMillIdAndDeletedFalseOrderByPriceDateDesc(
            LocalDate startDate, LocalDate endDate, Long millId);

    /**
     * Find the latest wheat price before a given date for a specific mill.
     */
    @Query("SELECT d FROM DailyWheatPrice d WHERE d.priceDate < :date AND d.millId = :millId AND d.deleted = false ORDER BY d.priceDate DESC")
    List<DailyWheatPrice> findLatestBeforeDate(@Param("date") LocalDate date, @Param("millId") Long millId);

    /**
     * Find the latest wheat price before a given date (any mill).
     */
    @Query("SELECT d FROM DailyWheatPrice d WHERE d.priceDate < :date AND d.deleted = false ORDER BY d.priceDate DESC")
    List<DailyWheatPrice> findLatestBeforeDate(@Param("date") LocalDate date);

    /**
     * Check if price exists for a date and mill.
     */
    boolean existsByPriceDateAndMillIdAndDeletedFalse(LocalDate priceDate, Long millId);

    /**
     * Find by ID.
     */
    Optional<DailyWheatPrice> findByIdAndDeletedFalse(Long id);
}

