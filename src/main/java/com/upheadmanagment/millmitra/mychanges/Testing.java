/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.mychanges;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.enums.OptionType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.DispatchDeliveryService;
import com.upheadmanagment.millmitra.service.InboundService;
import com.upheadmanagment.millmitra.service.SaudaService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/mill-mitra/test")
@Tag(name = "Testing APIs")
public class Testing {

    @Autowired
    private UserAuthProvider authProvider;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private CacheManager cacheManager;
    @Autowired
    private DispatchDeliveryService dispatchDeliveryService;
    @Autowired
    private InboundService inboundService;
//    @Autowired
//    private TableColumnManager tableColumnManager;

    @GetMapping
    public ResponseEntity<Object> Test(@RequestParam Long text) throws AppException, InvalidArgumentException {
        Cache cache = cacheManager.getCache("state");
        if (cache != null && cache.get(text) != null) {
            log.info("Cache HIT: {}", cache.get(text).get());
        } else {
            log.info("Cache MISS");
        }
        GlobalResponse<Object> response = new GlobalResponse<>();
        LocalDateTime instant = authProvider.getUser().getUpdatedAt();
//        response.setData(OptionType.getNotContains(text));
        response.setStatus(HttpStatus.OK.value());
        try {
            response.setMessage(massagesUtil.languageProcess("BrokerService.createBroker.AppException.message", null));
        } catch (InvalidArgumentException  e) {
            throw new RuntimeException(e);
        }
        return  new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/download")
    public ResponseEntity<Object> downloadCsv(@RequestParam LocalDateTime date) {
        List<InboundResponseDTO> inboundDetails = inboundService.getInboundDetailsByDate(date);
            //System.out.println(inboundDetails);
        if (inboundDetails.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).body("No data found for the given date");
        }

        StringBuilder csvData = new StringBuilder();
        csvData.append("SL,Vehicle No.,Partys Name,Pkts,Weight,Moisture,H.L,Refraction\n");

        int serialNumber = 1;
        for (InboundResponseDTO inbound : inboundDetails) {
            for (InboundingDTO details : inbound.getInboundingDetails()) {
                String baseData = serialNumber + ","
                        + (details.getShipment().getTruckNumber() != null ? details.getShipment().getTruckNumber() : "") + ","
                        + (details.getBroker() != null ? details.getBroker().getName() : (details.getParty() != null ? details.getParty().getName() : "")) + ","
                        + (details.getShipment().getBags() != null ? details.getShipment().getBags() : "") + ","
                        + (details.getShipment().getWeight() != null ? details.getShipment().getWeight() : "");

                // Initial Quality Check Row
                csvData.append(baseData)
                        .append(",").append(details.getInitialQualityCheckReport() != null && details.getInitialQualityCheckReport().getMoisture() != null ? details.getInitialQualityCheckReport().getMoisture() : "")
                        .append(",").append(details.getInitialQualityCheckReport() != null && details.getInitialQualityCheckReport().getHectorLiter() != null ? details.getInitialQualityCheckReport().getHectorLiter() : "")
                        .append(",").append(details.getInitialQualityCheckReport() != null && details.getInitialQualityCheckReport().getRefraction() != null ? details.getInitialQualityCheckReport().getRefraction() : "")
                        .append("\n");

                // Intermediate Quality Check Row (Fix: Keeping SL, Vehicle No., Party’s Name, Pkts, Weight empty)
                csvData.append(",,,,,") // Adding extra comma after Weight to maintain alignment
                        .append(details.getIntermediateQualityCheckReport() != null && details.getIntermediateQualityCheckReport().getMoisture() != null ? details.getIntermediateQualityCheckReport().getMoisture() : "")
                        .append(",").append(details.getIntermediateQualityCheckReport() != null && details.getIntermediateQualityCheckReport().getHectorLiter() != null ? details.getIntermediateQualityCheckReport().getHectorLiter() : "")
                        .append(",").append(details.getIntermediateQualityCheckReport() != null && details.getIntermediateQualityCheckReport().getRefraction() != null ? details.getIntermediateQualityCheckReport().getRefraction() : "")
                        .append("\n");

                serialNumber++;
            }
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,  "attachment; filename=inbound_data.csv")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv")
                .body(csvData.toString());
    }
}

