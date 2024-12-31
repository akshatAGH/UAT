/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SaudaTermDTO;
import com.upheadmanagment.millmitra.enums.SaudaTermEnums;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SaudaTermService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/mill-mitra/SaudaTerm")
@Tag(name = "SaudaTermEnums API")
public class SaudaTermController {

    @Autowired
    SaudaTermService saudaTermService;

    @Autowired
    private MassagesUtil massagesUtil;


    @GetMapping("/getByBhaavResponseId")
    public ResponseEntity<GlobalResponse<SaudaTermDTO>> getByBhaavResponseId(@RequestParam(name = "bhaavResponseId", required = true) Long bhaavResponseId) throws EntityNotFoundException, InvalidArgumentException {
        SaudaTermDTO saudaTermDTO = saudaTermService.getByBhaavResponseId(bhaavResponseId);

        // Creating response object
        GlobalResponse<SaudaTermDTO> response = new GlobalResponse<>();
        response.setData(saudaTermDTO);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        // Returning the response
        return new ResponseEntity<>(response, HttpStatus.OK);
    }



        @GetMapping("/getSaudaTerm")
        public Map<String, Object> getAllSaudaTermEnumss() {
            return Map.of(
                    "PaymentTerm", getPaymentTerms(),
                    "Weightment", getWeightmentTerms(),
                    "FinalWeightment", getFinalWeightmentTerms(),
                    "Packing", getPackingTerms(),
                    "Freight", getFreightTerms()
            );
        }

    @PutMapping("/editSaudaTerm")
    public ResponseEntity<GlobalResponse<Object>> editSaudaTermById(@RequestBody SaudaTermDTO saudaTermDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(saudaTermService.updateSaudaTerm(saudaTermDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }


        // Helper method to get PaymentTerm with descriptions
        private Map<String, String> getPaymentTerms() {
            return Arrays.stream(SaudaTermEnums.PaymentTerm.values())
                    .collect(Collectors.toMap(Enum::name, SaudaTermEnums.PaymentTerm::getDescription));
        }

        // Helper method to get Weightment terms
        private String[] getWeightmentTerms() {
            return Arrays.stream(SaudaTermEnums.Weightment.values())
                    .map(Enum::name)
                    .toArray(String[]::new);
        }

        // Helper method to get FinalWeightment terms
        private String[] getFinalWeightmentTerms() {
            return Arrays.stream(SaudaTermEnums.FinalWeightment.values())
                    .map(Enum::name)
                    .toArray(String[]::new);
        }

        // Helper method to get Packing terms
        private String[] getPackingTerms() {
            return Arrays.stream(SaudaTermEnums.Packing.values())
                    .map(Enum::name)
                    .toArray(String[]::new);
        }

        // Helper method to get Freight terms
        private String[] getFreightTerms() {
            return Arrays.stream(SaudaTermEnums.Freight.values())
                    .map(Enum::name)
                    .toArray(String[]::new);
        }


}
