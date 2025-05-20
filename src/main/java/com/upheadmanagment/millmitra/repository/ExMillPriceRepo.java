/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ExMillPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExMillPriceRepo extends JpaRepository<ExMillPrice, Long> {
    List<ExMillPrice> findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(Long productBagMappingId, List<Long> millId);

    Optional<ExMillPrice> findAllByProductBagMappingIdAndMillIdAndDeletedFalse(Long productBagMappingId, Long millId);

    List<ExMillPrice> findAllByMillIdInAndDeletedFalse(List<Long> millId);

    List<ExMillPrice> findAllByDeletedFalse();

    @Query("SELECT MAX(a.updatedAt) FROM ExMillPrice a")
    LocalDateTime findLastUpdateTime();

    Optional<ExMillPrice> findByIdAndDeletedFalse(Long id);
}
