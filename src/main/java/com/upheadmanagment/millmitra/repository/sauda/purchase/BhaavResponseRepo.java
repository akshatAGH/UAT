/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.purchase;

import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavResponse;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BhaavResponseRepo extends JpaRepository<BhaavResponse, Long> {
    List<BhaavResponse> findAllByBhaavBookIdAndDeletedFalse(Long bhaavBookId);

    @Query("SELECT CASE WHEN COUNT(br) > 0 THEN TRUE ELSE FALSE END FROM " +
            "BhaavResponse br WHERE br.bhaavBookId = :bhaavBookId AND br.approveStatus = com.upheadmanagment.millmitra.enums.global.ResponseStatus.COMMIT AND br.deleted = false")
    boolean isAnyApprovedAsCommit(@Param("bhaavBookId") Long bhaavBookId);


    List<BhaavResponse> findAllByApproveStatusAndCreatedAtBetweenAndDeletedFalse(ResponseStatus approveStatus, @Param("startDate") LocalDateTime startDate,
                                                                                 @Param("endDate") LocalDateTime endDate);

    List<BhaavResponse> findAllByInNegotiationProcessTrueAndCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                                                             @Param("endDate") LocalDateTime endDate);

    Optional<BhaavResponse> findByBhaavBookIdAndBrokerId(Long bhaavBookId, Long brokerId);

    Optional<BhaavResponse> findByBhaavBookIdAndPartyId(Long bhaavBookId, Long partyId);

    @Modifying
    @jakarta.transaction.Transactional
    @Query(value = "UPDATE bhaav_response SET hidden = :hidden WHERE id = :id", nativeQuery = true)
    void setHidden(@Param("id") Long id, @Param("hidden") boolean hidden);
}
