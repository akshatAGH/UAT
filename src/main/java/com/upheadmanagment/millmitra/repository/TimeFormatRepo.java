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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.upheadmanagment.millmitra.enums.Meridiem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;

import java.util.List;
import java.util.Optional;

import java.util.Optional;

import java.util.List;
import java.util.Optional;

@Repository
public interface TimeFormatRepo extends JpaRepository<TimeFormat, Long> {

    List<TimeFormat> findByFromHourGreaterThanEqualAndToHourLessThanEqualAndDeletedFalseOrderByFromHour(LocalTime fromHour, LocalTime toHour);

    List<TimeFormat> findAllByDeletedFalse();

    Page<TimeFormat> findAllByDeletedFalse(Pageable pageable);

    Optional<TimeFormat> findByIdAndDeletedFalse(Long id);

//    Optional<TimeFormat> findByToHourAndToHourMeridiemAndDeletedFalse(int toHour, Meridiem toHourMeridiem);
//    Optional<TimeFormat> findByToHourAndToHourMeridiemAndDeletedFalse(int toHour, Meridiem toHourMeridiem);

    List<TimeFormat> findAllByDeletedFalse();

    Page<TimeFormat> findAllByDeletedFalse(Pageable pageable);

    Optional<TimeFormat> findByIdAndDeletedFalse(Long id);

}
