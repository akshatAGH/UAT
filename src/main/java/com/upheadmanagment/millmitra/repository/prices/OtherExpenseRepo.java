/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.OtherExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OtherExpenseRepo extends JpaRepository<OtherExpense, Long> {

    /**
     * Find all other expenses by chakki flag.
     * chakki = true -> Chakki product expenses
     * chakki = false -> Non-chakki/Bulk product expenses
     */
    List<OtherExpense> findAllByChakkiAndDeletedFalseOrderByDisplayOrderAsc(boolean chakki);

    /**
     * Find all other expenses by chakki flag and mill ID.
     */
    List<OtherExpense> findAllByChakkiAndMillIdAndDeletedFalseOrderByDisplayOrderAsc(boolean chakki, Long millId);

    /**
     * Find all other expenses for a specific mill.
     */
    List<OtherExpense> findAllByMillIdAndDeletedFalseOrderByChakkiAscDisplayOrderAsc(Long millId);

    /**
     * Find all other expenses.
     */
    List<OtherExpense> findAllByDeletedFalseOrderByChakkiAscDisplayOrderAsc();

    /**
     * Find by expense name, chakki flag and mill ID.
     */
    Optional<OtherExpense> findByExpenseNameAndChakkiAndMillIdAndDeletedFalse(
            String expenseName, boolean chakki, Long millId);

    /**
     * Find by expense name and chakki flag.
     */
    Optional<OtherExpense> findByExpenseNameAndChakkiAndDeletedFalse(String expenseName, boolean chakki);

    /**
     * Find by ID.
     */
    Optional<OtherExpense> findByIdAndDeletedFalse(Long id);

    /**
     * Check if expense exists by name, chakki and mill.
     */
    boolean existsByExpenseNameAndChakkiAndMillIdAndDeletedFalse(String expenseName, boolean chakki, Long millId);
}

