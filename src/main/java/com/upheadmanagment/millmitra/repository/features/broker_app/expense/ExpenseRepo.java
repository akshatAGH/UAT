/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.expense;

import com.upheadmanagment.millmitra.entity.features.broker_app.expense.Expense;
import com.upheadmanagment.millmitra.enums.features.ExpenseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepo extends JpaRepository<Expense, Long> {
    Optional<Expense> findByIdAndDeletedFalse(Long id);

    List<Expense> findAllByDeletedFalse();

    @Query("""
                SELECT e FROM Expense e
                WHERE e.deleted = false
                AND (:userId IS NULL OR e.userId = :userId)
                AND (:status IS NULL OR e.expenseStatus = :status)
            """)
    List<Expense> findAllWithFilters(
            @Param("userId") Long userId,
            @Param("status") ExpenseStatus status
    );

    @Query("""
                SELECT e.expenseStatus, COALESCE(SUM(e.amount), 0)
                FROM Expense e
                WHERE e.deleted = false
                AND (:userId IS NULL OR e.userId = :userId)
                GROUP BY e.expenseStatus
            """)
    List<Object[]> getExpenseSummary(Long userId);

    @Query("""
                SELECT e FROM Expense e
                WHERE e.deleted = false
                AND e.userId = :userId
                AND e.expenseDate BETWEEN :startDate AND :endDate
                ORDER BY e.expenseDate DESC
            """)
    List<Expense> findByUserIdAndDateRange(
            @Param("userId") Long userId,
            @Param("startDate") java.time.LocalDate startDate,
            @Param("endDate") java.time.LocalDate endDate
    );
}
