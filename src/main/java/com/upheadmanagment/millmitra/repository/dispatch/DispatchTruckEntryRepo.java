/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.dispatch;

import com.upheadmanagment.millmitra.entity.dispatch.DispatchTruckEntry;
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
public interface DispatchTruckEntryRepo extends JpaRepository<DispatchTruckEntry, Long> {

    interface DispatchTruckEntryInfo {
        Long getId();
        String getTruckNumber();
        LocalDateTime getInTime();
        LocalDateTime getEntryDate();
        LocalDateTime getCreatedAt();
        LocalDateTime getExitDateTime();
    }

    List<DispatchTruckEntry> findAllByDeletedFalse();

    List<DispatchTruckEntry> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime start, LocalDateTime end);

    Page<DispatchTruckEntry> findAllByDeletedFalse(Pageable pageable);

    Page<DispatchTruckEntry> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAt, LocalDateTime deletedAt, Pageable pageable);

    Optional<DispatchTruckEntry> findByIdAndDeletedFalse(Long id);

    List<DispatchTruckEntry> findByTruckNumberContainingIgnoreCaseAndDeletedFalse(String truckNumber);

    List<DispatchTruckEntry> findByChallanNumberContainingIgnoreCaseAndDeletedFalse(String challanNumber);

    List<DispatchTruckEntry> findByCustomerContainingIgnoreCaseAndDeletedFalse(String customer);

    @Query("SELECT d FROM DispatchTruckEntry d WHERE d.entryDate BETWEEN :startDate AND :endDate AND d.deleted = false")
    List<DispatchTruckEntry> findByEntryDateBetweenAndDeletedFalse(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    List<DispatchTruckEntry> findByParkingStationAndDeletedFalse(String parkingStation);

    Optional<DispatchTruckEntry> findTopByChallanNumberIgnoreCaseAndDeletedFalseOrderByCreatedAtDesc(String challanNumber);

    Optional<DispatchTruckEntry> findTopByTruckNumberIgnoreCaseAndDeletedFalseOrderByCreatedAtDesc(String truckNumber);

    @Query(
            value = "SELECT d.id as id, d.truck_number as truckNumber, d.in_time as inTime, d.entry_date as entryDate, d.created_at as createdAt, d.exit_date_time as exitDateTime FROM dispatch_truck_entry d WHERE JSON_OVERLAPS(d.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND d.deleted = 'false' ORDER BY d.entry_date DESC",
            nativeQuery = true
    )
    List<DispatchTruckEntryInfo> findTruckInfoByDeletedFalseAndAssociatedMillIdsIn(
            @Param("associatedMillIds") String associatedMillIds
    );
}
