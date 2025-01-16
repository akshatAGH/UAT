/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.InboundDetails;
import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.repository.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReportingService {


    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private ShipmentService shipmentService;
    @Autowired
    private ProductBhaavBookService productBhaavBookService;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private InboundService inboundService;

    public ReportDTO generateReport(LocalDateTime startDate, LocalDateTime endDate, Long brokerId, SaudaStatus saudaStatus) {

        List<SaudaBook> saudaBooks = saudaBookRepo.findAll();
        List<ProductSaudaResponse> productResponses = productSaudaResponseRepo.findAll();
        List<InboundDetails> inboundDetails = inboundDetailsRepo.findAll();
        List<Shipment> shipments = shipmentRepo.findAll();

        List<SaudaBookDTO> saudaBookReport = saudaBooks.stream().map(saudaService::mapToSaudaEntity).collect(Collectors.toList());
        List<ProductSaudaResponseDTO> productResponseReport = productResponses.stream().map(productBhaavBookService::mapFromProductSaudaResponseEntity).collect(Collectors.toList());
        List<InboundingDTO> inboundDetailsReport = inboundDetails.stream().map(inboundService::mapRelatedEntitiesToDTO).collect(Collectors.toList());
        List<ShipmentDTO> shipmentReport = shipments.stream().map(shipmentService::mapFromShipmentEntity).collect(Collectors.toList());

        int totalTrucks = saudaBooks.stream().mapToInt(SaudaBook::getTruck).sum();
        BigDecimal totalQuantity = saudaBooks.stream().map(SaudaBook::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);

        return ReportDTO.builder()
                .saudaBookReport(saudaBookReport)
                .productResponseReport(productResponseReport)
                .inboundDetailsReport(inboundDetailsReport)
                .shipmentReport(shipmentReport)
                .totalTrucks(totalTrucks)
                .totalQuantity(totalQuantity)
                .build();
    }

}

