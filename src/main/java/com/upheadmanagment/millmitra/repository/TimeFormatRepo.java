/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Region;
import com.upheadmanagment.millmitra.entity.TimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

import java.util.List;
import java.util.Optional;

@Repository
public interface TimeFormatRepo extends JpaRepository<TimeFormat, Long> {
    @Query("SELECT t FROM TimeFormat t " +
            "WHERE (t.fromHourMeridiem = 'AM' OR (t.fromHourMeridiem = 'PM' AND t.fromHour < 12)) " +
            "AND (t.fromHourMeridiem = CASE WHEN FUNCTION('HOUR', CURRENT_TIMESTAMP) < 12 THEN 'AM' ELSE 'PM' END " +
            "AND t.fromHour BETWEEN :startHour AND FUNCTION('HOUR', CURRENT_TIMESTAMP))")
    List<TimeFormat> findTimeFormatsWithinRange(@Param("startHour") int startHour);


    List<TimeFormat> findAllByDeletedFalse();

    Page<TimeFormat> findAllByDeletedFalse(Pageable pageable);

    Optional<TimeFormat> findByIdAndDeletedFalse(Long id);

}
