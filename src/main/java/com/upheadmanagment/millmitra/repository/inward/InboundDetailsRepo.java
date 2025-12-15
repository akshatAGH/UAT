/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.repository.helper.InboundInfoWithClaim;
import com.upheadmanagment.millmitra.repository.helper.YearlyDeal;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InboundDetailsRepo extends JpaRepository<InboundDetails, Long> {

    @Query(value = """
                SELECT new com.upheadmanagment.millmitra.repository.helper.InboundInfoWithClaim(
                    b, s, qc, iw, ur
                )
            FROM InboundDetails b
            LEFT JOIN Shipment s ON b.shipmentId = s.id
            LEFT JOIN QCClaim qc ON b.intermediateQualityCheckReportId = qc.id
            LEFT JOIN InwardWeight iw ON b.inwardWeightId = iw.id
            LEFT JOIN UnloadingReport ur ON b.unloadingReportId = ur.id
            WHERE b.createdAt BETWEEN :createdAtAfter AND :createdAtBefore
            AND b.deleted = false
            """)
    Page<InboundInfoWithClaim> findAllByCreatedAtBetweenAndDeletedFalse(
            @Param("createdAtAfter") LocalDateTime createdAtAfter, @Param("createdAtBefore") LocalDateTime createdAtBefore, Pageable pageable);

    @Query(value = """
                SELECT new com.upheadmanagment.millmitra.repository.helper.InboundInfoWithClaim(
                    b, s, qc, iw, ur
                )
            FROM InboundDetails b
            LEFT JOIN Shipment s ON b.shipmentId = s.id
            LEFT JOIN QCClaim qc ON b.intermediateQualityCheckReportId = qc.id
            LEFT JOIN InwardWeight iw ON b.inwardWeightId = iw.id
            LEFT JOIN UnloadingReport ur ON b.unloadingReportId = ur.id
            WHERE b.createdAt BETWEEN :createdAtAfter AND :createdAtBefore
            AND b.deleted = false
            """)
    List<InboundInfoWithClaim> findAllByCreatedAtBetweenAndDeletedFalse(
            @Param("createdAtAfter") LocalDateTime createdAtAfter, @Param("createdAtBefore") LocalDateTime createdAtBefore);

    @Query(value = """
                SELECT new com.upheadmanagment.millmitra.repository.helper.InboundInfoWithClaim(
                    b, s, qc, iw, ur
                )
            FROM InboundDetails b
            LEFT JOIN Shipment s ON b.shipmentId = s.id
            LEFT JOIN QCClaim qc ON b.intermediateQualityCheckReportId = qc.id
            LEFT JOIN InwardWeight iw ON b.inwardWeightId = iw.id
            LEFT JOIN UnloadingReport ur ON b.unloadingReportId = ur.id
            WHERE b.paymentCompletionTime BETWEEN :createdAtAfter AND :createdAtBefore
            AND b.deleted = false
            """)
    Page<InboundInfoWithClaim> findAllByPaymentAtBetweenAndDeletedFalse(
            @Param("createdAtAfter") LocalDateTime createdAtAfter, @Param("createdAtBefore") LocalDateTime createdAtBefore, Pageable pageable);

    @Query(value = """
                SELECT new com.upheadmanagment.millmitra.repository.helper.InboundInfoWithClaim(
                    b, s, qc, iw, ur
                )
            FROM InboundDetails b
            LEFT JOIN Shipment s ON b.shipmentId = s.id
            LEFT JOIN QCClaim qc ON b.intermediateQualityCheckReportId = qc.id
            LEFT JOIN InwardWeight iw ON b.inwardWeightId = iw.id
            LEFT JOIN UnloadingReport ur ON b.unloadingReportId = ur.id
            WHERE b.paymentCompletionTime BETWEEN :createdAtAfter AND :createdAtBefore
            AND b.deleted = false
            """)
    List<InboundInfoWithClaim> findAllByPaymentAtBetweenAndDeletedFalse(
            @Param("createdAtAfter") LocalDateTime createdAtAfter, @Param("createdAtBefore") LocalDateTime createdAtBefore);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.id = :id " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
            "AND b.deleted = 'false'",
            nativeQuery = true)
    Optional<InboundDetails> findByIdAndMillIdsWithinAndDeletedFalse(
            @Param("id") Long id, @Param("millIds") String millIds);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.sauda_status IN :saudaStatuses " +
            "AND b.created_at BETWEEN :startDate AND :endDate",
            nativeQuery = true)
    List<InboundDetails> findAllBySaudaStatusesAndCreatedAtBetween(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.sauda_status IN :saudaStatuses " +
            "AND b.payment_completion_time BETWEEN :startDate AND :endDate",
            nativeQuery = true)
    List<InboundDetails> findAllBySaudaStatusesAndPaymentCompletionTimeBetween(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    Optional<InboundDetails> findByShipmentIdAndSaudaId(Long shipmentId, Long saudaId);

    @Query(value = "select id from UnloadingReport where id = :unloadingReportId")
    Optional<Long> findIdByUnloadingReportId(Long unloadingReportId);

    Optional<InboundDetails> findByUnloadingReportId(Long unloadingReportId);

    Optional<InboundDetails> findByInwardWeightIdAndDeletedFalse(Long inwardWeightId);

    @Query(
            value = "SELECT * FROM inbound_details b " +
                    "WHERE b.created_at BETWEEN :createdAt AND :createdAt2 " +
                    "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) )",
            nativeQuery = true
    )
    List<InboundDetails> findByCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(@Param("createdAt") LocalDateTime createdAt, @Param("createdAt2") LocalDateTime createdAt2, @Param("millIds") String millIds);

    Optional<InboundDetails> findByIdAndDeletedFalse(Long id);

    @Modifying
    @Transactional
    @Query(value = "update InboundDetails set totalClaimCount = totalClaimCount + :claimCount where id = :id")
    void updateClaimCount(Long id, Integer claimCount);

    @Modifying
    @Transactional
    @Query(value = "update InboundDetails set totalClaimCount = totalClaimCount - 1 where id = :id")
    void claimUpdate(Long id);

    List<InboundDetails> findAllByInitialQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<InboundDetails> findAllByIntermediateQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<InboundDetails> findAllByInwardWeightIdInAndDeletedFalseAndCreatedAtBetween(List<Long> inwardWeightIds, LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<InboundDetails> findAllByUnloadingReportIdInAndDeletedFalseAndCreatedAtBetween(List<Long> unloadingReportId, LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<InboundDetails> findAllByTotalClaimCountGreaterThanAndCreatedAtBetweenAndDeletedFalse(int totalClaimCountIsGreaterThan, LocalDateTime fromDate, LocalDateTime toDate);

    List<InboundDetails> findAllByDeletedFalse();

    @Query(
            value = "SELECT * FROM inbound_details b " +
                    "WHERE JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) )",
            nativeQuery = true
    )
    List<InboundDetails> findAllByDeletedFalseAndMillIdsWithin(@Param("millIds") String millIds);

    List<InboundDetails> findByCreatedAtBetweenAndDeletedFalse(LocalDateTime localDateTime, LocalDateTime localDateTime1);

    @Query(
            value = "SELECT * FROM inbound_details b " +
                    "WHERE b.sauda_status IN :saudaStatuses " +
                    "AND b.created_at BETWEEN :startDate AND :endDate " +
                    "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) )",
            nativeQuery = true
    )
    List<InboundDetails> findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("millIds") String millIds
    );


    @Query(
            value = "SELECT * FROM inbound_details b " +
                    "WHERE b.sauda_status IN :saudaStatuses " +
                    "AND b.payment_completion_time BETWEEN :startDate AND :endDate " +
                    "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) )",
            nativeQuery = true
    )
    List<InboundDetails> findAllBySaudaStatusesAndPaymentCompletionTimeBetweenAndMillIdsWithin(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("millIds") String millIds
    );

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.created_at BETWEEN :createdAt AND :createdAt2 " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
            "AND b.deleted = 'false'",
            nativeQuery = true
    )
    List<InboundDetails> findAllByInitialQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
            @Param("createdAt") LocalDateTime createdAt,
            @Param("createdAt2") LocalDateTime createdAt2,
            @Param("millIds") String millsJson);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.total_claim_count > :totalClaimCount " +
            "AND b.created_at BETWEEN :fromDate AND :toDate " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
            "AND b.deleted = 'false'",
            nativeQuery = true)
    List<InboundDetails> findAllByTotalClaimCountGreaterThanAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
            @Param("totalClaimCount") int totalClaimCount,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("millIds") String millIds);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.intermediate_quality_check_report_id IS NOT NULL " +
            "AND b.created_at BETWEEN :fromDate AND :toDate " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
            "AND b.deleted = 'false'",
            nativeQuery = true)
    List<InboundDetails> findAllByIntermediateQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("millIds") String millIds);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.unloading_report_id IN :unloadingReportIds " +
            "AND b.created_at BETWEEN :fromDate AND :toDate " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
            "AND b.deleted = 'false'",
            nativeQuery = true)
    List<InboundDetails> findAllByUnloadingReportIdInAndDeletedFalseAndCreatedAtBetweenAndMillIdsWithin(
            @Param("unloadingReportIds") List<Long> unloadingReportIds,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("millIds") String millIds);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.inward_weight_id IN :inwardWeightIds " +
            "AND b.created_at BETWEEN :fromDate AND :toDate " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
            "AND b.deleted = 'false'",
            nativeQuery = true)
    List<InboundDetails> findAllByInwardWeightIdInAndDeletedFalseAndCreatedAtBetweenAndMillIdsWithin(
            @Param("inwardWeightIds") List<Long> inwardWeightIds,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("millIds") String millIds);

    @Query("""
            SELECT b FROM InboundDetails b
            LEFT JOIN Shipment s ON b.shipmentId = s.id
            WHERE s.supplierEntity.id = :partyId
            AND b.createdAt > :createdAt
            AND b.saudaStatus IN :saudaStatus
            AND b.deleted = false
            """)
    List<InboundDetails> findAllByPartyIdAndCreatedAtAfter(
            @Param("partyId") Long partyId,
            @Param("createdAt") LocalDateTime createdAt,
            @Param("saudaStatus") List<SaudaStatus> saudaStatus);

    @Query("""
            SELECT new com.upheadmanagment.millmitra.repository.helper.YearlyDeal(
                b, sb, st, s
            ) FROM InboundDetails b
            LEFT JOIN Shipment s ON b.shipmentId = s.id
            LEFT JOIN SaudaBook sb ON b.saudaId = sb.id
            LEFT JOIN SaudaTerm st ON sb.bhaavResponseId = st.bhaavResponseId
            WHERE s.supplierEntity.id = :partyId
            AND b.createdAt > :createdAt
            AND b.saudaStatus IN :saudaStatus
            AND b.deleted = false
            """)
    List<YearlyDeal> findByPartyIdAndCreatedAtAfter(
            @Param("partyId") Long partyId,
            @Param("createdAt") LocalDateTime createdAt,
            @Param("saudaStatus") List<SaudaStatus> saudaStatus);
}