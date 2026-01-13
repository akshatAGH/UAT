/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.production.Repackaging;
import com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RepackagingRepo extends JpaRepository<Repackaging, Long> {
    
    List<Repackaging> findAllByDeletedFalse();
    
    Optional<Repackaging> findByIdAndDeletedFalse(Long id);
    
    List<Repackaging> findAllByOutsourceMainProductAndDeletedFalse(OutsourceMainProduct outsourceMainProduct);
    
    @Query("SELECT r FROM Repackaging r WHERE r.deleted = false AND r.createdAt BETWEEN :startDate AND :endDate")
    List<Repackaging> findAllByDateRangeAndDeletedFalse(@Param("startDate") LocalDateTime startDate, 
                                                          @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT r FROM Repackaging r WHERE r.outsourceMainProduct.id = :productId AND r.deleted = false ORDER BY r.createdAt DESC")
    List<Repackaging> findAllByOutsourceMainProductIdAndDeletedFalse(@Param("productId") Long productId);
}
