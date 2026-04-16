/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.settings.production.ShiftIdLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShiftIdLogRepo extends JpaRepository<ShiftIdLog, Long> {
    @Query("SELECT s FROM ShiftIdLog s WHERE (:givenTime BETWEEN s.startTime AND s.endTime)")
    Optional<ShiftIdLog> findShiftLogByTime(@Param("givenTime") LocalDateTime givenTime);

    List<ShiftIdLog> findAllByEndTimeBetween(LocalDateTime endTimeAfter, LocalDateTime endTimeBefore);

    Optional<ShiftIdLog> findByShiftIdAndDeletedFalse(String shiftId);

    List<ShiftIdLog> findAllByStartTimeBetween(LocalDateTime start, LocalDateTime end);

}
