/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.inward.GatePass;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface GatePassRepo extends JpaRepository<GatePass, Long> {

    /**
     * Find all gate passes that are not deleted
     */
    List<GatePass> findAllByDeletedFalse();

    List<GatePass> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime start, LocalDateTime end);

    /**
     * Find all gate passes with pagination that are not deleted
     */
    Page<GatePass> findAllByDeletedFalse(Pageable pageable);

    Page<GatePass> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAt, LocalDateTime deletedAt, Pageable pageable);

    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE g.created_at BETWEEN :startDate AND :endDate AND JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            nativeQuery = true
    )
    List<GatePass> findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("associatedMillIds") String associatedMillIds
    );

    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE g.created_at BETWEEN :startDate AND :endDate AND JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            countQuery = "SELECT COUNT(*) FROM gate_pass g WHERE g.created_at BETWEEN :startDate AND :endDate AND JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.deleted = 'false'",
            nativeQuery = true
    )
    Page<GatePass> findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("associatedMillIds") String associatedMillIds,
            Pageable pageable
    );

    /**
     * Find a gate pass by ID that is not deleted
     */
    Optional<GatePass> findByIdAndDeletedFalse(Long id);

    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE g.id = :id AND JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.deleted = 'false' LIMIT 1",
            nativeQuery = true
    )
    Optional<GatePass> findByIdAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("id") Long id,
            @Param("associatedMillIds") String associatedMillIds
    );

    /**
     * Find gate passes by truck number
     */
    List<GatePass> findByTruckNumberContainingIgnoreCaseAndDeletedFalse(String truckNumber);

    /**
     * Find gate passes by invoice number
     */
    List<GatePass> findByInvoiceNumberContainingIgnoreCaseAndDeletedFalse(String invoiceNumber);

    /**
     * Find gate passes by supplier name
     */
    List<GatePass> findBySupplierContainingIgnoreCaseAndDeletedFalse(String supplier);

    /**
     * Find gate passes by arrival date range
     */
    @Query("SELECT g FROM GatePass g WHERE g.arrivalDate BETWEEN :startDate AND :endDate AND g.deleted = false")
    List<GatePass> findByArrivalDateBetweenAndDeletedFalse(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    /**
     * Find gate passes by parking station
     */
    List<GatePass> findByParkingStationAndDeletedFalse(String parkingStation);

    /**
     * Find the most recent gate pass by invoice number (exact, case-insensitive), not deleted.
     * Used to stamp exit time when payment is completed.
     */
    Optional<GatePass> findTopByInvoiceNumberIgnoreCaseAndDeletedFalseOrderByCreatedAtDesc(String invoiceNumber);

    /**
     * Find the most recent gate pass by truck number (exact, case-insensitive), not deleted.
     * Fallback when invoice number is absent.
     */
    Optional<GatePass> findTopByTruckNumberIgnoreCaseAndDeletedFalseOrderByCreatedAtDesc(String truckNumber);

    // ==================== Associated Mill IDs Based Queries ====================

    /**
     * Find all gate passes by associated mill IDs (not deleted)
     */
    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            nativeQuery = true
    )
    List<GatePass> findAllByDeletedFalseAndAssociatedMillIdsIn(
            @Param("associatedMillIds") String associatedMillIds
    );

    /**
     * Find all gate passes by associated mill IDs with pagination (not deleted)
     */
    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            countQuery = "SELECT COUNT(*) FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.deleted = 'false'",
            nativeQuery = true
    )
    Page<GatePass> findAllByDeletedFalseAndAssociatedMillIdsIn(
            @Param("associatedMillIds") String associatedMillIds,
            Pageable pageable
    );

    /**
     * Find gate passes by arrival date range and associated mill IDs
     */
    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.arrival_date BETWEEN :startDate AND :endDate AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            nativeQuery = true
    )
    List<GatePass> findByArrivalDateBetweenAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("associatedMillIds") String associatedMillIds
    );

    /**
     * Find gate passes by arrival date range and associated mill IDs with pagination
     */
    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.arrival_date BETWEEN :startDate AND :endDate AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            countQuery = "SELECT COUNT(*) FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.arrival_date BETWEEN :startDate AND :endDate AND g.deleted = 'false'",
            nativeQuery = true
    )
    Page<GatePass> findByArrivalDateBetweenAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("associatedMillIds") String associatedMillIds,
            Pageable pageable
    );

    /**
     * Find gate passes by truck number and associated mill IDs
     */
    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND LOWER(g.truck_number) LIKE LOWER(CONCAT('%', :truckNumber, '%')) AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            nativeQuery = true
    )
    List<GatePass> findByTruckNumberContainingIgnoreCaseAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("truckNumber") String truckNumber,
            @Param("associatedMillIds") String associatedMillIds
    );

    /**
     * Find gate passes by invoice number and associated mill IDs
     */
    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND LOWER(g.invoice_number) LIKE LOWER(CONCAT('%', :invoiceNumber, '%')) AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            nativeQuery = true
    )
    List<GatePass> findByInvoiceNumberContainingIgnoreCaseAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("invoiceNumber") String invoiceNumber,
            @Param("associatedMillIds") String associatedMillIds
    );

    /**
     * Find gate passes by supplier name and associated mill IDs
     */
    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND LOWER(g.supplier) LIKE LOWER(CONCAT('%', :supplier, '%')) AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            nativeQuery = true
    )
    List<GatePass> findBySupplierContainingIgnoreCaseAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("supplier") String supplier,
            @Param("associatedMillIds") String associatedMillIds
    );

    /**
     * Find gate passes by parking station and associated mill IDs
     */
    @Query(
            value = "SELECT g.*, (SELECT p.id FROM party p WHERE (p.name IS NOT NULL AND LOWER(p.name) = LOWER(g.supplier)) OR (p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(g.supplier)) LIMIT 1) AS supplier_entity_id FROM gate_pass g WHERE JSON_OVERLAPS(g.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND g.parking_station = :parkingStation AND g.deleted = 'false' ORDER BY g.arrival_date DESC",
            nativeQuery = true
    )
    List<GatePass> findByParkingStationAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("parkingStation") String parkingStation,
            @Param("associatedMillIds") String associatedMillIds
    );
}

