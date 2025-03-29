/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.SchedulerProperties;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SchedulerPropertiesRepo extends JpaRepository<SchedulerProperties, Long> {

    @Query("SELECT s.cronExpression FROM SchedulerProperties s WHERE s.property = ?1")
    Optional<String> findCronExpressionByProperty(SchedulerPropertyEnum property);

    Optional<SchedulerProperties> findByPropertyAndDeletedFalse(SchedulerPropertyEnum property);

    Optional<SchedulerProperties> findByProperty(SchedulerPropertyEnum property);

    List<SchedulerProperties> findAllByPropertyAndDeletedFalse(SchedulerPropertyEnum schedulerPropertyEnum);
}
