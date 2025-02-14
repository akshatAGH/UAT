/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.TimeFormat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;

@Repository
public interface TimeFormatRepo extends JpaRepository<TimeFormat, Long> {

    List<TimeFormat> findByFromHourGreaterThanEqualAndToHourLessThanEqualAndDeletedFalseOrderByFromHour(LocalTime fromHour, LocalTime toHour);
//    Optional<TimeFormat> findByToHourAndToHourMeridiemAndDeletedFalse(int toHour, Meridiem toHourMeridiem);
}
