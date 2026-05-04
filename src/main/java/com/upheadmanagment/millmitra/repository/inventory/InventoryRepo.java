/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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

    @Query("""
                SELECT i FROM Inventory i
                WHERE i.deleted = false
                  AND (
                       :search IS NULL OR
                       lower(i.name) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.nameHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.category) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.categoryHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.productSpecs) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.productSpecsHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.stockKeepingUnit) LIKE lower(concat('%', :search, '%'))
                  )
            """)
    List<Inventory> collectAllBySearching(@Param("search") String search);

    @Query("""
                SELECT i FROM Inventory i
                WHERE i.deleted = false
                  AND (
                       :search IS NULL OR
                       lower(i.name) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.nameHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.category) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.categoryHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.productSpecs) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.productSpecsHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(i.stockKeepingUnit) LIKE lower(concat('%', :search, '%'))
                  )
            """)
    Page<Inventory> collectAllBySearching(@Param("search") String search, Pageable pageable);


    @Query("""
                SELECT i FROM Inventory i
                WHERE i.deleted = false
                  AND TRIM(LOWER(i.name)) = TRIM(LOWER(:name))
                  AND TRIM(LOWER(i.category)) = TRIM(LOWER(:category))
                  AND TRIM(LOWER(i.productSpecs)) = TRIM(LOWER(:productSpecs))
            """)
    Optional<Inventory> findByNaturalKey(
            @Param("name") String name,
            @Param("category") String category,
            @Param("productSpecs") String productSpecs
    );

    List<Inventory> findAllByDeletedFalseAndNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(String search, String search1);

    Page<Inventory> findAllByDeletedFalseAndNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(
            String search, String search1, Pageable pageable
    );
}
