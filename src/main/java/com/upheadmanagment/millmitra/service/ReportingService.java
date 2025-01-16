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

    public ReportDTO generateReport(LocalDateTime startDate, LocalDateTime endDate, Long brokerId, SaudaStatus saudaStatus) {

        List<SaudaBook> saudaBooks = saudaBookRepo.findAll();
        List<ProductSaudaResponse> productResponses = productSaudaResponseRepo.findAll();
        List<InboundDetails> inboundDetails = inboundDetailsRepo.findAll();
        List<Shipment> shipments = shipmentRepo.findAll();

        List<SaudaBookDTO> saudaBookReport = saudaBooks.stream().map(this::mapToSaudaBookDTO).collect(Collectors.toList());
        List<ProductSaudaResponseDTO> productResponseReport = productResponses.stream().map(this::mapToProductSaudaResponseDTO).collect(Collectors.toList());
        List<InboundingDTO> inboundDetailsReport = inboundDetails.stream().map(this::mapToInboundingDTO).collect(Collectors.toList());
        List<ShipmentDTO> shipmentReport = shipments.stream().map(this::mapToShipmentDTO).collect(Collectors.toList());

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

    private SaudaBookDTO mapToSaudaBookDTO(SaudaBook saudaBook) {
        return SaudaBookDTO.builder()
                .saudaId(saudaBook.getSaudaId())
                .quantity(saudaBook.getQuantity())
                .price(saudaBook.getPrice())
                .brokerId(saudaBook.getBrokerId())
                .partyId(saudaBook.getPartyId())
                .status(saudaBook.getStatus())
                .expectedDeliveryDate(saudaBook.getExpectedDeliveryDate())
                .truck(saudaBook.getTruck())
                .truckDelivered(saudaBook.getTruckDelivered())
                .build();
    }

    private ProductSaudaResponseDTO mapToProductSaudaResponseDTO(ProductSaudaResponse productResponse) {
        return ProductSaudaResponseDTO.builder()
                .productSaudaId(productResponse.getProductSaudaId())
                .productUnitPrice(productResponse.getProductUnitPrice())
                .freightUnitPrice(productResponse.getFreightUnitPrice())
                .quantity(productResponse.getQuantityPerQuintal())
                .responseTimeStamps(productResponse.getResponseTimeStamps())
                .supplierStatus(productResponse.getSupplierStatus())
                .officerStatus(productResponse.getOfficerStatus())
                .build();
    }

    private InboundingDTO mapToInboundingDTO(InboundDetails inboundDetails) {
        return InboundingDTO.builder()
                .paymentAmount(inboundDetails.getPaymentAmount())
                .deductedPaymentAmount(inboundDetails.getDeductedPaymentAmount())
                .saudaStatus(inboundDetails.getSaudaStatus())
                .build();
    }

    private ShipmentDTO mapToShipmentDTO(Shipment shipment) {
        return ShipmentDTO.builder()
                .truckNumber(shipment.getTruckNumber())
                .arrivalDate(shipment.getArrivalDate())
                .driverName(shipment.getDriverName())
                .supplier(shipment.getSupplier())
                .weight(shipment.getWeight())
                .freightAmount(shipment.getFreightAmount())
                .build();
    }

    @Autowired
    public void setSaudaBookRepo(SaudaBookRepo saudaBookRepo) {
        this.saudaBookRepo = saudaBookRepo;
    }
}

