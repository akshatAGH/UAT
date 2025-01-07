/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.InboundDetails;
import com.upheadmanagment.millmitra.entity.InwardWeight;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InboundDetailsRepo extends JpaRepository<InboundDetails, Long> {

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.sauda_status IN :saudaStatuses " +
            "AND b.created_at BETWEEN :startDate AND :endDate",
            nativeQuery = true)
    List<InboundDetails> findAllBySaudaStatusesAndCreatedAtBetween(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    Optional<InboundDetails> findByShipmentIdAndSaudaId(Long shipmentId, Long saudaId);

    List<InboundDetails> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);
}
