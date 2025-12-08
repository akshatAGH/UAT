/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.setting;

import com.upheadmanagment.millmitra.entity.settings.production.ShiftProperties;
import com.upheadmanagment.millmitra.enums.production.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShiftPropertiesRepo extends JpaRepository<ShiftProperties, Long> {
    Optional<ShiftProperties> findByIdAndDeletedFalse(Long id);

    List<ShiftProperties> findAllByDeletedFalse();

    Optional<ShiftProperties> findByStatingShiftTrueAndDeletedFalse();

    Optional<ShiftProperties> findByStatingShiftFalseAndDeletedFalse();

    Optional<ShiftProperties> findByShiftAndDeletedFalse(Shift shift);

    Optional<ShiftProperties> findByShiftNotAndDeletedFalse(Shift shift);
}
