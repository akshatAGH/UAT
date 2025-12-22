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
import java.util.Optional;

/**
 * Repository interface for managing Visit entities.
 * Provides methods to perform CRUD operations and custom queries on Visit data.
 */
@Repository
public interface VisitRepo extends JpaRepository<Visit, Long> {

    Optional<Visit> findByIdAndDeletedFalse(Long id);

    @Query(value = """
            SELECT v FROM Visit v WHERE v.deleted = false
            AND (:userId IS NULL OR v.userId = :userId)
            AND (:status IS NULL OR v.visitStatus = :status)
            AND (
                (:visitDate IS NOT NULL AND v.visitDate = :visitDate)
                OR
                (:visitDate IS NULL
                    AND (:startDate IS NULL OR v.visitDate >= :startDate)
                    AND (:endDate IS NULL OR v.visitDate <= :endDate)
                )
            )
            """)
    Page<Visit> findAllByDeletedFalse(
            @Param("userId") Long userId,
            @Param("visitDate") LocalDate visitDate,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("status") VisitStatus status,
            Pageable pageable
    );

    Page<Visit> findAllByUserIdAndDeletedFalse(Long userId, Pageable pageable);
}

