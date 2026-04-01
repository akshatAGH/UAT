/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.DailyGoalProducts;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * DailyGoalProductsRepo repository interface for managing DailyGoalProducts entities.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@Repository
public interface DailyGoalProductsRepo extends JpaRepository<DailyGoalProducts, Long> {

    List<DailyGoalProducts> findAllByDailyGoalIdAndDeletedFalse(Long dailyGoalId);

    void deleteAllByDailyGoalId(Long dailyGoalId);
}

