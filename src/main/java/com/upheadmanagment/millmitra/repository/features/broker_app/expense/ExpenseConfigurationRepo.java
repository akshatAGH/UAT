/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.expense;

import com.upheadmanagment.millmitra.entity.features.broker_app.expense.ExpenseConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing ExpenseConfiguration entities.
 * Provides methods to fetch and manage reimbursement rate configurations for sales persons.
 *
 * @author Akshat Garg
 * @since 04-06-26
 */
@Repository
public interface ExpenseConfigurationRepo extends JpaRepository<ExpenseConfiguration, Long> {


    Optional<ExpenseConfiguration> findByIdAndDeletedFalse(Long id);

    Optional<ExpenseConfiguration> findByUserIdAndDeletedFalse(Long userId);

    List<ExpenseConfiguration> findAllByDeletedFalse();

    /**
     * Check if an expense configuration exists for a specific user
     */
    @Query("""
            SELECT CASE WHEN COUNT(ec) > 0 THEN true ELSE false END
            FROM ExpenseConfiguration ec
            WHERE ec.deleted = false
            AND ec.userId = :userId
            """)
    boolean existsActiveConfigForUser(@Param("userId") Long userId);

    /**
     * Find expense configuration for multiple users
     */
    @Query("""
            SELECT ec FROM ExpenseConfiguration ec
            WHERE ec.deleted = false
            AND ec.userId IN :userIds
            """)
    List<ExpenseConfiguration> findByUserIdsAndDeletedFalse(@Param("userIds") List<Long> userIds);
}

