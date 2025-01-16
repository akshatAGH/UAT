/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaudaBookRepo extends JpaRepository<SaudaBook, Long> {

    @Query("SELECT saudaId FROM SaudaBook")
    List<String> collectAllSaudaIds();

    Optional<SaudaBook> findByBhaavResponseId(Long bhaavResponseId);

    List<SaudaBook> findAllByCreatedAtBetweenAndStatusNot(LocalDateTime startDate, LocalDateTime endDate, SaudaStatus status);

    List<SaudaBook> findAllByPartyIdAndStatusNot(Long partyId, SaudaStatus status);

    List<SaudaBook> findAllByBrokerIdAndStatusNot(Long brokerId, SaudaStatus status);

    List<SaudaBook> findAllByStatusNot(SaudaStatus status);

    List<SaudaBook> findAllByBhaavId(Long bhaavId);

    @Query("SELECT s FROM SaudaBook s WHERE s.expectedDeliveryDate BETWEEN :startDate AND :endDate AND s.brokerId = :brokerId AND s.status != :status")
    List<SaudaBook> findAllByDateRangeAndBrokerIdAndStatusNot(LocalDateTime startDate, LocalDateTime endDate, Long brokerId, SaudaStatus status);

}
