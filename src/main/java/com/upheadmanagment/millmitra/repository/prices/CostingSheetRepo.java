/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.CostingSheet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CostingSheetRepo extends JpaRepository<CostingSheet, Long> {
    List<CostingSheet> findAllByProductBagMappingId(Long productBagMappingId);

    // Soft-delete aware methods to match project conventions
    List<CostingSheet> findAllByDeletedFalse();

    Optional<CostingSheet> findByIdAndDeletedFalse(Long id);

    List<CostingSheet> findAllByProductBagMappingIdAndDeletedFalse(Long productBagMappingId);

    boolean existsByIdAndDeletedFalse(Long id);
}

