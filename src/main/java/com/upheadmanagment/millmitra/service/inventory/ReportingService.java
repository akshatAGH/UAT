/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.upheadmanagment.millmitra.dto.helper.GroupedReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.ShipmentDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.ReportDTO;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.repository.inward.ShipmentRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaBookRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReportingService extends BaseService {

    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private SaudaService saudaService;

    /**
     * generateGroupedSaudaReport - Generates a grouped Sauda report.
     * <p>
     * Logic:
     * This method retrieves SaudaBooks based on the provided date range or all if no dates are provided.
     * It filters out specific statuses, maps them to DTOs, and groups them by expected delivery date.
     * It also retrieves related shipments and includes them in the report.
     *
     * @param startDate The start date for filtering SaudaBooks.
     * @param endDate   The end date for filtering SaudaBooks.
     * @return A list of grouped Sauda reports as GroupedReportDTOs.
     */
    public List<GroupedReportDTO> generateGroupedSaudaReport(LocalDateTime startDate, LocalDateTime endDate) {
        List<SaudaBook> saudaBooks;
        if (startDate == null || endDate == null) {
            saudaBooks = saudaBookRepo.findAllByDeletedFalse().stream()
                    .filter(saudaBook -> !List.of(SaudaStatus.UNLOADING_COMPLETE, SaudaStatus.PAYMENT_COMPLETED, SaudaStatus.CLOSED)
                            .contains(saudaBook.getStatus()))
                    .toList();
        } else {
            saudaBooks = saudaBookRepo.findAllByCreatedAtBetweenAndDeletedFalse(startDate, endDate).stream()
                    .filter(saudaBook -> !List.of(SaudaStatus.UNLOADING_COMPLETE, SaudaStatus.PAYMENT_COMPLETED, SaudaStatus.CLOSED)
                            .contains(saudaBook.getStatus()))
                    .toList();
        }


        List<Shipment> shipments = shipmentRepo.findAllBySaudaBookIds(
                saudaBooks.stream().map(SaudaBook::getId).collect(Collectors.toList())
        );

        List<SaudaBookDTO> saudaBookDTOs = saudaBooks.stream()
                .map(saudaService::mapToSaudaBookEntity)
                .toList();

        List<ShipmentDTO> shipmentDTOs = shipments.stream()
                .map(super::mapFromShipmentEntity)
                .toList();

        return saudaBookDTOs.stream()
                .filter(sauda -> sauda.getExpectedDeliveryDate() != null)
                .collect(Collectors.groupingBy(sauda -> sauda.getExpectedDeliveryDate().toLocalDate()))
                .entrySet()
                .stream()
                .map(entry -> {
                    LocalDate date = entry.getKey();
                    List<ReportDTO> information = entry.getValue().stream()
                            .map(sauda -> {
                                List<ShipmentDTO> saudaShipments = shipmentDTOs.stream()
                                        .filter(shipment -> shipment.getSaudaId().equals(sauda.getId()))
                                        .toList();
                                return ReportDTO.builder()
                                        .date(sauda.getExpectedDeliveryDate().toLocalDate())
                                        .sauda(sauda)
                                        .shipment(saudaShipments)
                                        .build();
                            })
                            .toList();
                    return GroupedReportDTO.builder()
                            .date(date)
                            .information(information)
                            .build();
                })
                .toList();
    }

}
