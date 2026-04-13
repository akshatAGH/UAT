/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.InventorySupplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventorySupplierRepo extends JpaRepository<InventorySupplier, Long> {

    List<InventorySupplier> findAllByDeletedFalse();

    Page<InventorySupplier> findAllByDeletedFalse(Pageable pageable);

    Optional<InventorySupplier> findByIdAndDeletedFalse(Long id);

    boolean existsByGstNoAndDeletedFalse(String gstNo);

    boolean existsByGstNoAndIdNotAndDeletedFalse(String gstNo, Long id);

    boolean existsByPanNoAndDeletedFalse(String panNo);

    boolean existsByPanNoAndIdNotAndDeletedFalse(String panNo, Long id);

    boolean existsByContactNumberAndDeletedFalse(String contactNumber);

    boolean existsByContactNumberAndIdNotAndDeletedFalse(String contactNumber, Long id);

    List<InventorySupplier> findAllByStateAndDeletedFalse(String state);

    @Query("SELECT s FROM InventorySupplier s WHERE s.deleted = false AND " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "s.contactNumber LIKE CONCAT('%', :search, '%') OR " +
            "LOWER(s.gstNo) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(s.panNo) LIKE LOWER(CONCAT('%', :search, '%')))")
    List<InventorySupplier> searchAllByDeletedFalse(@Param("search") String search);

    @Query("SELECT s FROM InventorySupplier s WHERE s.deleted = false AND " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "s.contactNumber LIKE CONCAT('%', :search, '%') OR " +
            "LOWER(s.gstNo) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(s.panNo) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<InventorySupplier> searchAllByDeletedFalse(@Param("search") String search, Pageable pageable);
}

