/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepo extends JpaRepository<Inventory, Long> {
    Optional<Inventory> findByStockKeepingUnitAndDeletedFalse(String stockKeepingUnit);

    boolean existsByStockKeepingUnitAndDeletedFalse(String stockKeepingUnit);

    List<Inventory> findAllByDeletedFalse();

    Optional<Inventory> findByIdAndDeletedFalse(Long id);

    List<Inventory> findAllByCategoryAndDeletedFalse(String category);

    Optional<Inventory> findByStockKeepingUnit(String productSku);

    Page<Inventory> findAllByDeletedFalse(Pageable pageable);

    List<Inventory> findAllByDeletedFalseAndNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(String search, String search1);

    Page<Inventory> findAllByDeletedFalseAndNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(
            String search, String search1, Pageable pageable
    );
}
