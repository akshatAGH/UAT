/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.purchase;

import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    Optional<SaudaBook> findByIdAndDeletedFalse(Long id);

    List<SaudaBook> findAllByCreatedAtBetweenAndStatusNotAndDeletedFalse(LocalDateTime startDate, LocalDateTime endDate, SaudaStatus status);

    List<SaudaBook> findAllByCreatedAtBetweenAndStatusNotAndDeletedFalseOrderByCreatedAtDescIdDesc(
            LocalDateTime startDate, LocalDateTime endDate, SaudaStatus status);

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

    // ── Visibility management (bypass @SQLRestriction via native queries) ──

    /** Returns every hidden sauda regardless of mill scoping. ADMIN only. */
    @Query(value = "SELECT * FROM sauda_book WHERE hidden = true AND deleted = false", nativeQuery = true)
    List<SaudaBook> findAllHidden();

    /** Toggle the hidden flag directly — bypasses @SQLRestriction. */
    @Modifying
    @jakarta.transaction.Transactional
    @Query(value = "UPDATE sauda_book SET hidden = :hidden WHERE id = :id", nativeQuery = true)
    void setHidden(@Param("id") Long id, @Param("hidden") boolean hidden);

    /** Lookup by id ignoring the hidden restriction (needed to unhide). */
    @Query(value = "SELECT * FROM sauda_book WHERE id = :id AND deleted = false", nativeQuery = true)
    Optional<SaudaBook> findByIdIgnoreHidden(@Param("id") Long id);
}
