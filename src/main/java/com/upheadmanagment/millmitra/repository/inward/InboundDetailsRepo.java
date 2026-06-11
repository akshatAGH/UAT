/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.repository.helper.InboundInfoWithClaim;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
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
            LEFT JOIN QCClaim qc ON qc.qualityCheckReportId = COALESCE(b.finalQualityCheckReportId, b.intermediateQualityCheckReportId)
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
            LEFT JOIN QCClaim qc ON qc.qualityCheckReportId = COALESCE(b.finalQualityCheckReportId, b.intermediateQualityCheckReportId)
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
            LEFT JOIN QCClaim qc ON qc.qualityCheckReportId = COALESCE(b.finalQualityCheckReportId, b.intermediateQualityCheckReportId)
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
            LEFT JOIN QCClaim qc ON qc.qualityCheckReportId = COALESCE(b.finalQualityCheckReportId, b.intermediateQualityCheckReportId)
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
            "AND b.created_at BETWEEN :startDate AND :endDate " +
            "AND b.deleted = false " +
            "AND (b.hidden = false OR b.hidden IS NULL)",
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

    @Query(value = """
            SELECT b.* FROM inbound_details b
            INNER JOIN unloading_report ur ON ur.id = b.unloading_report_id AND ur.deleted = 'false'
            WHERE b.sauda_status IN (:saudaStatuses)
            AND b.deleted = false
            AND (
              CASE
                WHEN ur.total_bags IS NOT NULL AND ur.total_bags > 0 THEN ur.updated_at
                ELSE b.payment_completion_time
              END
            ) BETWEEN :startDate AND :endDate
            """, nativeQuery = true)
    List<InboundDetails> findAllBySaudaStatusesAndInwardSummaryDateBetween(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query(value = """
            SELECT b.* FROM inbound_details b
            INNER JOIN unloading_report ur ON ur.id = b.unloading_report_id AND ur.deleted = 'false'
            WHERE b.sauda_status IN (:saudaStatuses)
            AND b.deleted = false
            AND JSON_OVERLAPS(b.mill_ids, CAST(:millIds AS JSON))
            AND (
              CASE
                WHEN ur.total_bags IS NOT NULL AND ur.total_bags > 0 THEN ur.updated_at
                ELSE b.payment_completion_time
              END
            ) BETWEEN :startDate AND :endDate
            """, nativeQuery = true)
    List<InboundDetails> findAllBySaudaStatusesAndInwardSummaryDateBetweenAndMillIdsWithin(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("millIds") String millIds);

    Optional<InboundDetails> findByShipmentIdAndSaudaId(Long shipmentId, Long saudaId);

    @Query(value = "select id from UnloadingReport where id = :unloadingReportId")
    Optional<Long> findIdByUnloadingReportId(Long unloadingReportId);

    Optional<InboundDetails> findByUnloadingReportId(Long unloadingReportId);

    Optional<InboundDetails> findTopByShipmentIdAndDeletedFalseOrderByCreatedAtDesc(Long shipmentId);

    Optional<InboundDetails> findByInwardWeightIdAndDeletedFalse(Long inwardWeightId);

    @Query(
            value = "SELECT * FROM inbound_details b " +
                    "WHERE b.created_at BETWEEN :createdAt AND :createdAt2 " +
                    "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
                    "AND b.deleted = false " +
                    "AND (b.hidden = false OR b.hidden IS NULL)",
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

    @Modifying
    @Transactional
    @Query("update InboundDetails set totalClaimCount = :claimCount where id = :id")
    void setTotalClaimCount(@Param("id") Long id, @Param("claimCount") int claimCount);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM InboundDetails b WHERE b.id = :id")
    Optional<InboundDetails> findByIdForUpdate(@Param("id") Long id);

    List<InboundDetails> findAllByInitialQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<InboundDetails> findAllByIntermediateQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<InboundDetails> findAllByInwardWeightIdInAndDeletedFalseAndCreatedAtBetween(List<Long> inwardWeightIds, LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<InboundDetails> findAllByUnloadingReportIdInAndDeletedFalseAndCreatedAtBetween(List<Long> unloadingReportId, LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    List<InboundDetails> findAllByUnloadingReportIdInAndDeletedFalse(Collection<Long> unloadingReportIds);

    List<InboundDetails> findAllByTotalClaimCountGreaterThanAndCreatedAtBetweenAndDeletedFalse(int totalClaimCountIsGreaterThan, LocalDateTime fromDate, LocalDateTime toDate);

    List<InboundDetails> findAllByDeletedFalse();

    @Query(
            value = "SELECT * FROM inbound_details b " +
                    "WHERE JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
                    "AND b.deleted = false " +
                    "AND (b.hidden = false OR b.hidden IS NULL)",
            nativeQuery = true
    )
    List<InboundDetails> findAllByDeletedFalseAndMillIdsWithin(@Param("millIds") String millIds);

    List<InboundDetails> findByCreatedAtBetweenAndDeletedFalse(LocalDateTime localDateTime, LocalDateTime localDateTime1);

    List<InboundDetails> findByCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDescIdDesc(
            LocalDateTime localDateTime, LocalDateTime localDateTime1);

    @Query(
            value = "SELECT * FROM inbound_details b " +
                    "WHERE b.created_at BETWEEN :createdAt AND :createdAt2 " +
                    "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
                    "AND b.deleted = false " +
                    "AND (b.hidden = false OR b.hidden IS NULL) " +
                    "ORDER BY b.created_at DESC, b.id DESC",
            nativeQuery = true
    )
    List<InboundDetails> findByCreatedAtBetweenAndDeletedFalseAndMillIdsWithinOrderByCreatedAtDescIdDesc(
            @Param("createdAt") LocalDateTime createdAt,
            @Param("createdAt2") LocalDateTime createdAt2,
            @Param("millIds") String millIds);

    @Query(
            value = "SELECT * FROM inbound_details b " +
                    "WHERE b.sauda_status IN :saudaStatuses " +
                    "AND b.created_at BETWEEN :startDate AND :endDate " +
                    "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) ) " +
                    "AND b.deleted = false " +
                    "AND (b.hidden = false OR b.hidden IS NULL)",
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

    @Query(value = """
            SELECT * FROM inbound_details b
            WHERE b.id = (
                SELECT bd.id FROM inbound_details bd
                WHERE bd.created_at BETWEEN :fromDate AND :toDate
                AND bd.invoice_number IS NOT NULL AND bd.invoice_number <> '' AND bd.deleted = false
                ORDER BY COALESCE(bd.payment_completion_time, '2999-12-31 23:59:59') DESC, bd.id DESC LIMIT 1
                )
            """, nativeQuery = true)
    Optional<InboundDetails> findLatestInvoiceNumber(
            @Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.id = (" +
            "    SELECT bd.id FROM inbound_details bd " +
            "    WHERE bd.created_at BETWEEN :fromDate AND :toDate " +
            "    AND bd.invoice_number IS NOT NULL AND bd.invoice_number <> '' " +
            "    AND bd.deleted = false " +
            "    AND JSON_OVERLAPS(bd.mill_ids, CAST(:millIds AS JSON))" +
            "    ORDER BY COALESCE(bd.payment_completion_time, '2999-12-31 23:59:59') DESC, bd.id DESC LIMIT 1" +
            ")",
            nativeQuery = true)
    Optional<InboundDetails> findLatestInvoiceNumberWithMillFilter(
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("millIds") String millIds);

    @Query("""
            select b from InboundDetails b
            where b.id = (
                select min(bd.id) from InboundDetails bd
                where bd.createdAt BETWEEN :startOfMonth AND :endOfMonth
                AND bd.deleted = false
                )
            """)
    Optional<InboundDetails> monthlyFirstRecord(
            @Param("startOfMonth") LocalDateTime startOfMonth, @Param("endOfMonth") LocalDateTime endOfMonth);

    @Query(value = "SELECT * FROM inbound_details b " +
            "WHERE b.id = (" +
            "    SELECT MIN(bd.id) FROM inbound_details bd " +
            "    WHERE bd.created_at BETWEEN :startOfMonth AND :endOfMonth " +
            "    AND bd.deleted = false " +
            "    AND JSON_OVERLAPS(bd.mill_ids, CAST(:millIds AS JSON))" +
            ")",
            nativeQuery = true)
    Optional<InboundDetails> monthlyFirstRecordWithMillFilter(
            @Param("startOfMonth") LocalDateTime startOfMonth,
            @Param("endOfMonth") LocalDateTime endOfMonth,
            @Param("millIds") String millIds);

    @Query("""
            select count(b) from InboundDetails b
            where b.paymentCompletionTime >= (select bd1.paymentCompletionTime from InboundDetails bd1 where bd1.id = :startId)
            and b.paymentCompletionTime <= (select bd2.paymentCompletionTime from InboundDetails bd2 where bd2.id = :endId)
            and b.deleted = false
            """)
    long countByIdBetweenAndDeletedFalse(@Param("startId") Long startId, @Param("endId") Long endId);

    /**
     * Find the InboundDetails record that holds the highest (latest) invoice number
     * within the given financial-year window.
     * <p>
     * The invoice numbers follow the fixed-width format SAP/NW/PA{YY}/{NNNN}, so a
     * plain DESC sort on the varchar column correctly returns the highest sequence.
     * <p>
     * Uses payment_completion_time so that payments are always attributed to the
     * correct financial year regardless of when the gate-pass was created.
     */
    @Query(value = """
            SELECT * FROM inbound_details b
            WHERE b.id = (
                SELECT bd.id FROM inbound_details bd
                WHERE bd.payment_completion_time BETWEEN :fromDate AND :toDate
                AND bd.invoice_number IS NOT NULL AND bd.invoice_number <> ''
                AND bd.deleted = false
                ORDER BY bd.invoice_number DESC LIMIT 1
            )
            """, nativeQuery = true)
    Optional<InboundDetails> findLatestInvoiceNumberByFinancialYear(
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate);

    /**
     * Count ALL InboundDetails records within the given financial-year window.
     * Uses COALESCE(payment_completion_time, created_at) so records without a payment
     * date are still counted via their creation date.
     * Sequence = count + 1, ensuring the first PDF of the FY gets 0001.
     */
    @Query(value = """
            SELECT COUNT(*) FROM inbound_details b
            WHERE COALESCE(b.payment_completion_time, b.created_at) BETWEEN :fromDate AND :toDate
            AND b.deleted = false
            """, nativeQuery = true)
    long countInvoicesInFinancialYear(
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate);

    @Query("""
            select b.saudaId as saudaId,
                   coalesce(sum(b.finalWeight), 0) as deliveredWeight
            from InboundDetails b
            where b.deleted = false
              and b.saudaId in :saudaIds
            group by b.saudaId
            """)
    List<SaudaDeliveredWeightInfo> sumDeliveredWeightBySaudaIds(@Param("saudaIds") List<Long> saudaIds);

    interface SaudaDeliveredWeightInfo {
        Long getSaudaId();

        BigDecimal getDeliveredWeight();
    }

    /**
     * Count InboundDetails records for a specific sauda with the given payment status (not deleted).
     * Used to calculate truckInParking: trucks whose inbound is complete but payment not yet done.
     */
    long countBySaudaIdAndSaudaStatusAndDeletedFalse(Long saudaId, SaudaStatus saudaStatus);

    /**
     * Count InboundDetails records for a specific sauda (not deleted), regardless of status.
     * Used to determine how many trucks have started the inbound process for a sauda.
     */
    long countBySaudaIdAndDeletedFalse(Long saudaId);

    @Modifying
    @Transactional
    @Query(value = "UPDATE inbound_details SET hidden = :hidden WHERE sauda_id = :saudaId", nativeQuery = true)
    void setHiddenBySaudaId(@Param("saudaId") Long saudaId, @Param("hidden") boolean hidden);
}
