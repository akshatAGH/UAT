/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.purchase;

import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaudaBookRepo extends JpaRepository<SaudaBook, Long> {

    @Query("SELECT saudaId FROM SaudaBook")
    List<String> collectAllSaudaIds();

    Optional<SaudaBook> findByBhaavResponseId(Long bhaavResponseId);

    Optional<SaudaBook> findByBhaavResponseIdAndDeletedFalse(Long bhaavResponseId);

    List<SaudaBook> findAllByCreatedAtBetweenAndStatusNotAndDeletedFalse(LocalDateTime startDate, LocalDateTime endDate, SaudaStatus status);

    List<SaudaBook> findAllByPartyIdAndStatusNotAndDeletedFalse(Long partyId, SaudaStatus status);

    List<SaudaBook> findAllByBrokerIdAndStatusNotAndDeletedFalse(Long brokerId, SaudaStatus status);

    List<SaudaBook> findAllByStatusNot(SaudaStatus status);

    List<SaudaBook> findAllByBhaavId(Long bhaavId);

    List<SaudaBook> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime startDate, LocalDateTime endDate);

    List<SaudaBook> findAllByDeletedFalse();

    List<SaudaBook> findAllByBhaavIdAndDeletedFalse(Long bhaavBookId);

    @Query("""
                select s from SaudaBook s
                join BhaavResponse br on br.id = s.bhaavResponseId and br.deleted = false
                where br.millId = :millId
                  and s.status not in :status
                  and s.createdAt between :startDate and :endDate
                  and s.deleted = false
                  and s.state = :stateId
            """)
    List<SaudaBook> findAllSummery(@Param("millId") Long millId,
                                   @Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate,
                                   @Param("status") List<SaudaStatus> status,
                                   @Param("stateId") Long stateId

    );
}
