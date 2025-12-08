/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.settings.Products;
import com.upheadmanagment.millmitra.entity.production.TotalSmallPacking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TotalSmallPackingRepo extends JpaRepository<TotalSmallPacking, Long> {
    Optional<TotalSmallPacking> findByProductAndCreatedAtBetween(Products product, LocalDateTime start, LocalDateTime end);

    List<TotalSmallPacking> findByProductOrderByCreatedAtDesc(Products product);

    List<TotalSmallPacking> findAllByShiftIdAndDeletedFalse(String shiftId);

    Optional<TotalSmallPacking> findByProductAndShiftIdAndDeletedFalse(Products product, String shiftId);
}
