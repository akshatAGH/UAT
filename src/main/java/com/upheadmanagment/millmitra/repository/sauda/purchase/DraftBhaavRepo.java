/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.purchase;

import com.upheadmanagment.millmitra.entity.sauda.purchase.DraftBhaav;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DraftBhaavRepo extends JpaRepository<DraftBhaav, Long> {
    List<DraftBhaav> findByApprovedFalseAndDraftFalseAndActiveTrueAndCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                                                                      @Param("endDate") LocalDateTime endDate);

//    @Query(value = "SELECT * FROM draft_bhaav b WHERE JSON_CONTAINS(b.mill_ids, CAST(:millId AS JSON)) AND b.created_at BETWEEN :startDate AND :endDate", nativeQuery = true)
//    List<DraftBhaav> findAllByMillIdAndCreatedAtBetween(@Param("millId") Long millId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query(value = "SELECT * FROM draft_bhaav b " +
            "WHERE JSON_OVERLAPS(b.mill_ids, CAST(:millIds AS JSON)) " +
            "AND b.created_at BETWEEN :startDate AND :endDate",
            nativeQuery = true)
//    List<DraftBhaav> findAllByMillIdAndCreatedAtBetween(@Param("millIds") List<Long> millIds,
    List<DraftBhaav> findAllByMillIdAndCreatedAtBetween(@Param("millIds") String millIds,
                                                        @Param("startDate") LocalDateTime startDate,
                                                        @Param("endDate") LocalDateTime endDate);

}
