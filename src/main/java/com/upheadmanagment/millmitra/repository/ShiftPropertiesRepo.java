/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ShiftProperties;
import com.upheadmanagment.millmitra.enums.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShiftPropertiesRepo extends JpaRepository<ShiftProperties, Long> {
    Optional<ShiftProperties> findByIdAndDeletedFalse(Long id);

    List<ShiftProperties> findAllByDeletedFalse();

    Optional<ShiftProperties> findByFromHourLessThanEqualAndToHourGreaterThanEqualAndDeletedFalse(LocalTime fromHour, LocalTime toHour);

    @Query("SELECT sp FROM ShiftProperties sp WHERE sp.fromHour > sp.toHour AND sp.deleted = false")
    Optional<ShiftProperties> findOvernightShift();

    Optional<ShiftProperties> findByShiftAndDeletedFalse(Shift shift);

    Optional<ShiftProperties> findByShiftNotAndDeletedFalse(Shift shift);
}
