/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoalProductBase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * MonthlyGoalProductBaseRepo repository interface for managing MonthlyGoalProductBase entities.
 *
 * @author SUNIT MAL
 * @since 12-29-25
 */
@Repository
public interface MonthlyGoalProductBaseRepo extends JpaRepository<MonthlyGoalProductBase, Long> {

    Optional<MonthlyGoalProductBase> findByIdAndDeletedFalse(Long id);

    Optional<MonthlyGoalProductBase> findByMonthlyGoalIdAndProductBagMappingIdAndDeletedFalse(
            Long monthlyGoalId, Long productBagMappingId);

    List<MonthlyGoalProductBase> findAllByMonthlyGoalIdAndDeletedFalse(Long monthlyGoalId);

    List<MonthlyGoalProductBase> findAllByMonthlyGoalIdInAndDeletedFalse(List<Long> monthlyGoalIds);

    List<MonthlyGoalProductBase> findAllByProductBagMappingIdAndDeletedFalse(Long productBagMappingId);

    List<MonthlyGoalProductBase> findAllByProductBagMappingIdInAndDeletedFalse(List<Long> productBagMappingIds);
}

