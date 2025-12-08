/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.purchase;

import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavResponse;
import com.upheadmanagment.millmitra.enums.global.MassageStatus;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import jakarta.transaction.Transactional;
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


    List<BhaavResponse> findAllByApproveStatus(ResponseStatus approveStatus);

    List<BhaavResponse> findAllByApproveStatusAndCreatedAtBetween(ResponseStatus approveStatus, @Param("startDate") LocalDateTime startDate,
                                                                  @Param("endDate") LocalDateTime endDate);

    List<BhaavResponse> findAllByInNegotiationProcess(boolean inNegotiationProcess);

    List<BhaavResponse> findAllByInNegotiationProcessTrueAndCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                                                             @Param("endDate") LocalDateTime endDate);

    Optional<BhaavResponse> findByBhaavBookIdAndBrokerId(Long bhaavBookId, Long brokerId);

    Optional<BhaavResponse> findByBhaavBookIdAndPartyId(Long bhaavBookId, Long partyId);

    List<Long> findAllBrokerIdByBhaavBookId(Long bhaavBookId);

    @Modifying
    @Transactional
    @Query("update BhaavResponse set sendMassageStatus = :sendMassageStatus where id = :id and deleted = false")
    void updateSendSMSStatus(Long id, MassageStatus sendMassageStatus);
}
