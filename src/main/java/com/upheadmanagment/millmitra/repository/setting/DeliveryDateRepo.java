/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.setting;

import com.upheadmanagment.millmitra.entity.settings.purchase.DeliveryDate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryDateRepo extends JpaRepository<DeliveryDate, Long> {
    boolean existsById(Long id);

    @Query(value = "SELECT * FROM delivery_date b WHERE JSON_CONTAINS(b.mill_ids, CAST(:millId AS JSON)) AND deleted = 'false'", nativeQuery = true)
    Optional<DeliveryDate> findByMillId(@Param("millId") Long millId);

    @Query(value = "SELECT * FROM delivery_date b WHERE JSON_OVERLAPS(b.mill_ids, CAST(:millIds AS JSON))  AND deleted = 'false' LIMIT 1", nativeQuery = true)
    Optional<DeliveryDate> findAnyByMillIds(@Param("millIds") String millIds);
//    Optional<DeliveryDate> findAnyByMillIds(@Param("millIds") List<Long> millIds);

    List<DeliveryDate> findAllByDeletedFalse();
}
