/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.Freight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


@Repository
public interface FreightRepo extends JpaRepository<Freight, Long> {
    Optional<Freight> findByIdAndDeletedFalse(Long id);

    Optional<Freight> findByRegionIdAndMillIdAndDeletedFalse(Long regionId, Long millId);

    List<Freight> findAllByDeletedFalse();

    boolean existsByRegionIdAndMillIdAndDeletedFalse(Long regionId, Long millId);

    Optional<Freight> findByRegionIdAndMillIdAndDeletedTrue(Long regionId, Long millId);

    @Query("SELECT MAX(f.updatedAt) FROM Freight f")
    LocalDateTime findLastUpdateTime();

    List<Freight> findAllByMillIdAndDeletedFalse(Long millId);

    List<Freight> findByRegionIdAndMillIdInAndDeletedFalse(Long regionId, List<Long> millIds);

    List<Freight> findAllByMillIdInAndDeletedFalse(List<Long> mills);
}
