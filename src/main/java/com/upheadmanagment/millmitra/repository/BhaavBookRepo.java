/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.BhaavBook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BhaavBookRepo extends JpaRepository<BhaavBook, Long> {

    @Query("SELECT price FROM BhaavBook WHERE id = :id")
    BigDecimal collectBasePrice(@PathVariable(name = "id") Long id);

    @Query("SELECT trucks FROM BhaavBook WHERE id = :id")
    int collectTargetTruckById(@PathVariable(name = "id") Long id);
//
//    @Query(value = "SELECT * FROM bhaav_book b WHERE JSON_CONTAINS(b.mill_ids, CAST(:millId AS JSON)) AND b.created_at BETWEEN :startDate AND :endDate", nativeQuery = true)
//    List<BhaavBook> findAllByMillIdAndCreatedAtBetween(@Param("millId") Long millId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query(value = "SELECT * FROM bhaav_book b " +
            "WHERE JSON_OVERLAPS(b.mill_ids, CAST(:millIds AS JSON)) " +
            "AND b.created_at BETWEEN :startDate AND :endDate",
            nativeQuery = true)
    List<BhaavBook> findAllByMillIdAndCreatedAtBetween(@Param("millIds") String millIds, //@Param("millIds") List<Long> millIds,
                                                       @Param("startDate") LocalDateTime startDate,
                                                       @Param("endDate") LocalDateTime endDate);


    @Query(value = "SELECT * FROM bhaav_book b WHERE JSON_CONTAINS(b.mill_ids, CAST(:millId AS JSON))", nativeQuery = true)
    Page<BhaavBook> findAllByMillId(@Param("millId") Long millId, Pageable pageable);

    @Query(value = "SELECT * FROM bhaav_book b WHERE JSON_CONTAINS(b.mill_ids, CAST(:millId AS JSON))", nativeQuery = true)
    List<BhaavBook> findAllByMillId(@Param("millId") Long millId);

    Page<BhaavBook> findAllByDeletedFalse(Pageable pageable);
}
