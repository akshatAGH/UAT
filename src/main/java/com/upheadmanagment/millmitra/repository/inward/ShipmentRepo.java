/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.inward.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShipmentRepo extends JpaRepository<Shipment, Long> {
    @Query("SELECT sh FROM Shipment sh WHERE sh.saudaId IN :saudaIds")
    List<Shipment> findAllBySaudaBookIds(List<Long> saudaIds);

    Optional<Shipment> findTopByTruckNumberIgnoreCaseAndDeletedFalseAndCreatedAtBetweenOrderByCreatedAtDesc(
            String truckNumber,
            LocalDateTime from,
            LocalDateTime to
    );

    /**
     * Count shipments linked to a specific sauda that are not deleted.
     * Used to calculate truckInParking in SaudaBookDTO.
     */
    long countBySaudaIdAndDeletedFalse(Long saudaId);

    @Modifying
    @jakarta.transaction.Transactional
    @Query(value = "UPDATE shipment SET hidden = :hidden WHERE sauda_id = :saudaId", nativeQuery = true)
    void setHiddenBySaudaId(@Param("saudaId") Long saudaId, @Param("hidden") boolean hidden);
}
