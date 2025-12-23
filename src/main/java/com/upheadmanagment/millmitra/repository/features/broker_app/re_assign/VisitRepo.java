/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.repository.features.broker_app.re_assign;

import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing Visit entities.
 * Provides methods to perform CRUD operations and custom queries on Visit data.
 */
@Repository
public interface VisitRepo extends JpaRepository<Visit, Long> {

    Optional<Visit> findByIdAndDeletedFalse(Long id);

//    @Query(value = """
//                SELECT v FROM Visit v WHERE v.deleted = false
//                AND (:userId IS NULL OR v.userId = :userId)
//                AND (:visitDate IS NULL OR FUNCTION('DATE', v.visitStart) = :visitDate)
//                AND (:status IS NULL OR v.visitStatus = :status)
//                AND (:millIds IS NULL OR FUNCTION('JSON_OVERLAPS', v.visitLocation, CAST(:millIds AS JSON)) = true)
//            """)
//    Page<Visit> findAllByDeletedFalse(
//            @Param("userId") Long userId,
//            @Param("visitDate") LocalDate visitDate,
//            @Param("status") VisitStatus status,
//            @Param("millIds") String millIds,
//            Pageable pageable
//    );

    @Query(value = """
                SELECT * FROM visit v WHERE v.deleted = false
                AND (:userId IS NULL OR v.user_id = :userId)
                AND (:visitDate IS NULL OR DATE(v.visit_start) = :visitDate)
                AND (:status IS NULL OR v.visit_status = :status)
                AND (:millIds IS NULL OR JSON_OVERLAPS( v.associated_mill_ids, cast(:millIds as JSON)) )
            """,  nativeQuery = true)
    Page<Visit> findAllByDeletedFalse(
            @Param("userId") Long userId,
            @Param("visitDate") LocalDate visitDate,
            @Param("status") String status,
            @Param("millIds") String millIds,
            Pageable pageable
    );

    Page<Visit> findAllByUserIdAndDeletedFalse(Long userId, Pageable pageable);
}
