/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ShiftProperties;
import com.upheadmanagment.millmitra.enums.Meridiem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShiftPropertiesRepo extends JpaRepository<ShiftProperties, Long> {
    Optional<ShiftProperties> findByIdAndDeletedFalse(Long id);

    List<ShiftProperties> findAllByDeletedFalse();

    Optional<ShiftProperties> findByToHourAndToHourMeridiemAndDeletedFalse(int toHour, Meridiem toHourMeridiem);

    Optional<ShiftProperties> findByFromHourAndToHourAndDeletedFalse(int from, int to);
}
